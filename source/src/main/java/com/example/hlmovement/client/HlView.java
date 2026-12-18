package com.example.hlmovement.client;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/**
 * HL1-style view motion:
 *  - bob while walking (camera roll and a small vertical sway, scaled by speed),
 *  - a roll punch when taking damage,
 *  - a dip of the camera on hard landings,
 *  - a sway of the held items in step with the walk.
 *
 * Vanilla bobbing is replaced by these methods (see GameRendererMixin).
 */
public final class HlView {
    private static float phase = 0.0F;
    /** 0..1, eased toward the speed-based target. */
    private static float bob = 0.0F;
    /** Roll punch in degrees. Decays every tick. */
    private static float punch = 0.0F;
    /** Vertical dip in blocks. Decays every tick. */
    private static float dip = 0.0F;

    private HlView() {
    }

    /** Called once per tick. speed is horizontal blocks per second. */
    public static void tick(double speed, boolean onGround) {
        float target = onGround ? (float) Math.min(1.0, speed / 8.0) : 0.0F;
        bob += (target - bob) * 0.25F;
        phase += 0.05F + bob * 0.45F;
        punch *= 0.8F;
        dip *= 0.85F;
    }

    public static void kickHurt(float degrees) {
        punch = Math.min(15.0F, punch + degrees);
    }

    public static void kickLand(float blocks) {
        dip = Math.max(dip, Math.min(0.15F, blocks));
    }

    /** Camera yaw offset in degrees: a small sway while walking. */
    public static float yawOffset() {
        return (float) Math.sin(phase) * bob * 2.0F;
    }

    /** Camera pitch offset in degrees: walk bob plus the damage kick. */
    public static float pitchOffset() {
        return (float) Math.sin(phase * 2.0F) * bob * 1.5F + punch * 0.5F;
    }

    /** Camera roll in degrees, as in v24: walk roll plus the damage punch. */
    public static float rollOffset() {
        return (float) Math.sin(phase) * bob * 0.6F + punch;
    }

    /** Replaces vanilla bobView: walking roll and sway. */
    public static void applyBob(PoseStack poseStack) {
        float roll = (float) Math.sin(phase) * bob * 0.6F;
        float y = (float) Math.sin(phase * 2.0F) * bob * 0.02F - dip;
        poseStack.translate(0.0F, y, 0.0F);
        poseStack.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(roll)));
    }

    /** Replaces vanilla bobHurt: roll punch from damage. */
    public static void applyHurt(PoseStack poseStack) {
        poseStack.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(punch)));
    }

    /** Sway of the held items, in step with the walk. */
    public static void applyHandShake(PoseStack poseStack) {
        float x = (float) Math.sin(phase) * bob * 0.015F;
        float y = (float) Math.abs(Math.cos(phase)) * bob * 0.01F;
        poseStack.translate(x, -y, 0.0F);
    }
}
