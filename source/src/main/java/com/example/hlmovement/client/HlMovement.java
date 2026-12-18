package com.example.hlmovement.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * GoldSrc (Half-Life 1) player movement, following the engine's PM_* functions:
 *
 *  PM_CheckJump  - jump is an instant velocity set (268 u/s), and holding jump re-jumps
 *                  on landing (bunny hop). The jump frame skips ground friction.
 *  PM_Friction   - on ground, friction with a stop speed (sv_friction 4, sv_stopspeed 100).
 *  PM_Accelerate - ground: wish speed 320 u/s. Air: wish speed capped at 30 u/s, so
 *                  only the velocity perpendicular to your view can grow (strafe jump).
 *  Gravity       - 800 u/s^2 in the air only.
 *
 * Physics runs at 100 Hz, like HL with fps_max 100: each 20 Hz Minecraft tick is split
 * into 5 sub-steps of 0.01 s. Strafe and bhop speed depends on the frame rate, so this
 * matches the standard 100 fps reference rather than your render FPS.
 *
 * Units: 1 Minecraft block = 1 m = 39.37 HL units. Internal physics is in blocks/s.
 */
public final class HlMovement {
    private static final double UNITS_PER_METER = 39.37;

    /** sv_maxspeed 320 u/s (about 8.1 m/s). */
    public static final double MAX_SPEED = 320.0 / UNITS_PER_METER;
    /** Air wish-speed cap of 30 u/s. This is what makes strafing gain speed. */
    public static final double AIR_SPEED_CAP = 30.0 / UNITS_PER_METER;
    /** sv_stopspeed 100 u/s. */
    public static final double STOP_SPEED = 100.0 / UNITS_PER_METER;
    /** sv_accelerate and sv_airaccelerate (both 10). */
    public static final double ACCELERATE = 10.0;
    /** sv_friction 4. */
    public static final double FRICTION = 4.0;
    /** sv_gravity 800 u/s^2. */
    public static final double GRAVITY = 800.0 / UNITS_PER_METER;
    /** Jump velocity 268 u/s, applied directly, not added. */
    public static final double JUMP_VELOCITY = 268.0 / UNITS_PER_METER;
    /**
     * Step height. HL's 18 u (0.457 blocks) is too low to climb slabs and stairs (0.5 blocks),
     * so this uses vanilla's 0.6 blocks, which keeps the HL physics otherwise unchanged.
     */
    public static final double STEP_HEIGHT = 0.6;

    /** Drop in blocks from which landing plays a sound. */
    private static final double FALL_SOUND_HEIGHT = 1.9;
    /** Drop in blocks from which the fall deals damage (HL: falls over 3 blocks hurt). */
    private static final double FALL_DAMAGE_HEIGHT = 3.0;

    private static final int SUBSTEPS = 5;
    private static final double DT = 0.05 / SUBSTEPS; // 0.01 s, 100 Hz
    private static final double TICKS_PER_SECOND = 20.0;
    private static final double VANILLA_WALK_ATTR = 0.1;
    /** Vanilla sprint raises MOVEMENT_SPEED by 30%. HL1 has no sprint, so it is removed here. */
    private static final double SPRINT_FACTOR = 1.3;

    /** Used to play the landing sound. */
    private static boolean wasOnGround = true;
    /** Largest downward speed reached while airborne. Small step-downs should not play the landing sound. */
    private static double peakFall = 0.0;
    /** Highest Y reached since leaving the ground. The fall height is this minus the landing Y. */
    private static double airTopY = Double.NaN;

    private static float lastHealth = -1.0F;
    private static double recentFall = 0.0;
    private static double swimDist = 0.0;
    private static double lastX = Double.NaN;
    private static double lastZ = Double.NaN;

    private HlMovement() {
    }

    /**
     * Vanilla keeps fluids, ladders, flight and elytra. HL movement covers normal
     * walking and falling.
     */
    public static boolean shouldApply(LocalPlayer player) {
        return !player.getAbilities().flying
                && !player.isFallFlying()
                && !player.isInWater()
                && !player.isInLava()
                && !player.onClimbable()
                && !player.isPassenger();
    }

    /**
     * Replaces LivingEntity.travel for the local player.
     *
     * @param input x = strafe (positive = left), z = forward. Already scaled for sneaking.
     */
    public static void travel(LocalPlayer player, Vec3 input) {
        // Step height for slabs and stairs. Local only.
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null && step.getBaseValue() != STEP_HEIGHT) {
            step.setBaseValue(STEP_HEIGHT);
        }

        boolean jumpHeld = isJumpHeld();

        // Wish direction from keys and view yaw.
        // Minecraft facing: forward = (-sin, cos), left = (cos, sin).
        double yaw = Math.toRadians(player.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double forward = input.z;
        double strafe = input.x;
        double wx = -sin * forward + cos * strafe;
        double wz = cos * forward + sin * strafe;
        double inputMag = Math.min(1.0, Math.hypot(forward, strafe));
        double wlen = Math.hypot(wx, wz);
        double dirX = wlen > 1.0E-6 ? wx / wlen : 0.0;
        double dirZ = wlen > 1.0E-6 ? wz / wlen : 0.0;

        double speedScale = Math.max(0.0,
                player.getAttributeValue(Attributes.MOVEMENT_SPEED) / VANILLA_WALK_ATTR);
        if (player.isSprinting()) {
            speedScale /= SPRINT_FACTOR;
        }
        double walkWish = MAX_SPEED * speedScale * inputMag;

        // Velocity: Minecraft per tick -> blocks per second.
        Vec3 dm = player.getDeltaMovement();
        double vx = dm.x * TICKS_PER_SECOND;
        double vy = dm.y * TICKS_PER_SECOND;
        double vz = dm.z * TICKS_PER_SECOND;
        boolean ground = player.onGround();

        for (int i = 0; i < SUBSTEPS; i++) {
            // PM_CheckJump: a jump sets the velocity directly. Ground friction is skipped
            // on this step and the air wish cap applies, which keeps speed on bhop.
            if (ground && jumpHeld) {
                vy = JUMP_VELOCITY;
                ground = false;
                HlSounds.playJump(player);
            }

            if (ground) {
                double[] f = friction(vx, vz);
                double[] a = accelerate(f[0], f[1], dirX, dirZ, walkWish);
                vx = a[0];
                vz = a[1];
                // Keep a small downward push so move() always re-detects the floor.
                // With vy = 0 the floor was lost every substep, which replayed the landing sound.
                vy = -GRAVITY * DT;
            } else {
                double airWish = Math.min(walkWish, AIR_SPEED_CAP);
                double[] a = accelerate(vx, vz, dirX, dirZ, airWish);
                vx = a[0];
                vz = a[1];
                vy -= GRAVITY * DT;
                peakFall = Math.max(peakFall, -vy);
            }

            double x0 = player.getX();
            double y0 = player.getY();
            double z0 = player.getZ();
            double mx = vx * DT;
            double my = vy * DT;
            double mz = vz * DT;
            player.move(MoverType.SELF, new Vec3(mx, my, mz));

            // If a collision blocked an axis, that velocity component is lost, as in HL's clip.
            double ax = player.getX() - x0;
            double ay = player.getY() - y0;
            double az = player.getZ() - z0;
            if (Math.abs(ax - mx) > 1.0E-5) {
                vx = ax / DT;
            }
            if (Math.abs(az - mz) > 1.0E-5) {
                vz = az / DT;
            }
            if (Math.abs(ay - my) > 1.0E-5) {
                vy = ay / DT;
            }
            ground = player.onGround();
            if (!ground) {
                airTopY = Double.isNaN(airTopY) ? player.getY() : Math.max(airTopY, player.getY());
            }
            if (ground && vy < 0.0) {
                vy = 0.0;
            }
        }

        if (ground) {
            // Landing sounds use the height dropped, not the speed.
            double drop = Double.isNaN(airTopY) ? 0.0 : airTopY - player.getY();
            if (!wasOnGround && drop >= FALL_SOUND_HEIGHT) {
                // Falls without damage use the land folder. Falls that deal damage play hurt/fall
                // from updateEffects instead.
                if (drop <= FALL_DAMAGE_HEIGHT) {
                    HlSounds.playLand(player);
                }
                HlView.kickLand((float) Math.min(peakFall, 10.0) * 0.02F);
            }
            airTopY = Double.NaN;
            peakFall = 0.0;
        }
        wasOnGround = ground;

        player.setDeltaMovement(vx / TICKS_PER_SECOND, vy / TICKS_PER_SECOND, vz / TICKS_PER_SECOND);
    }

    /**
     * Runs every tick, also in water and on ladders where HL physics is off.
     * Plays hurt sounds from the health change, and swim sounds from distance travelled in water.
     * Does not depend on vanilla hook names.
     */
    public static void updateEffects(LocalPlayer player) {
        float health = player.getHealth();
        if (lastHealth > 0.0F && health <= 0.0F) {
            // Death: play the death sound once, not the hurt sound.
            HlSounds.playDeath(player);
        } else if (health > 0.0F && lastHealth >= 0.0F && health < lastHealth) {
            boolean fall = recentFall > 3.0;
            boolean drown = player.getAirSupply() <= 0;
            HlSounds.playHurt(player, fall, drown);
            HlView.kickHurt(3.0F);
        }
        lastHealth = health;

        // Fall distance is remembered while airborne. It is cleared once on the ground,
        // after the damage check above.
        if (player.onGround()) {
            recentFall = 0.0;
        } else {
            recentFall = Math.max(recentFall, player.fallDistance);
        }

        double moved = Double.isNaN(lastX) ? 0.0 : Math.hypot(player.getX() - lastX, player.getZ() - lastZ);
        HlView.tick(moved * 20.0, player.onGround());

        if (player.isInWater() && !Double.isNaN(lastX)) {
            swimDist += Math.hypot(player.getX() - lastX, player.getZ() - lastZ);
            if (swimDist > 0.9) {
                HlSounds.playSwim(player);
                swimDist = 0.0;
            }
        } else {
            swimDist = 0.0;
        }
        lastX = player.getX();
        lastZ = player.getZ();
    }

    /** PM_Friction. Returns the new {vx, vz}. */
    private static double[] friction(double vx, double vz) {
        double speed = Math.hypot(vx, vz);
        if (speed < 1.0E-6) {
            return new double[]{vx, vz};
        }
        double control = Math.max(speed, STOP_SPEED);
        double newSpeed = Math.max(0.0, speed - control * FRICTION * DT);
        double k = newSpeed / speed;
        return new double[]{vx * k, vz * k};
    }

    /** PM_Accelerate. Returns the new {vx, vz}. */
    private static double[] accelerate(double vx, double vz, double dirX, double dirZ, double wishSpeed) {
        if (wishSpeed <= 0.0) {
            return new double[]{vx, vz};
        }
        double currentSpeed = vx * dirX + vz * dirZ;
        double addSpeed = wishSpeed - currentSpeed;
        if (addSpeed <= 0.0) {
            return new double[]{vx, vz};
        }
        double accel = Math.min(ACCELERATE * DT * wishSpeed, addSpeed);
        return new double[]{vx + accel * dirX, vz + accel * dirZ};
    }

    private static boolean isJumpHeld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.screen == null && mc.options.keyJump.isDown();
    }
}
