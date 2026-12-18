package com.example.hlmovement.client;

import com.example.hlmovement.HlSoundIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sound events. Each event lists several .ogg files in sounds.json, and Minecraft picks
 * one of them at random each time it plays. That gives the random variety from the
 * HL folders.
 */
public final class HlSounds {
    public static final SoundEvent STEP_DEFAULT = event("step/default");
    public static final SoundEvent STEP_METAL = event("step/metal");
    public static final SoundEvent STEP_SOIL = event("step/soil");
    public static final SoundEvent STEP_CERAMIC = event("step/ceramic");
    public static final SoundEvent STEP_LADDER = event("step/ladder");
    public static final SoundEvent STEP_BARS = event("step/bars");
    public static final SoundEvent STEP_SWIM = event("step/swim");
    public static final SoundEvent JUMP = event("jump");
    public static final SoundEvent LAND = event("land");
    public static final SoundEvent HURT_PAIN = event("hurt/pain");
    public static final SoundEvent HURT_FALL = event("hurt/fall");
    public static final SoundEvent HURT_DROWN = event("hurt/drown");
    public static final SoundEvent ACTION = event("action");
    public static final SoundEvent SWORD_HIT = event("sword/hit");
    public static final SoundEvent SWORD_MISS = event("sword/miss");
    public static final SoundEvent BOW_SHOOT = event("bow/shoot");
    public static final SoundEvent DEATH = event("death");

    private HlSounds() {
    }

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(HlSoundIds.MOD_ID, path));
    }

    // ---- Footsteps -------------------------------------------------------------------

    /**
     * Footstep. Thin blocks (carpet, snow layers, pressure plates) are skipped, and the
     * block under them is used, so a carpet takes the sound of the block it lies on.
     */
    public static void playStep(LocalPlayer player, BlockPos pos, BlockState state) {
        BlockState surface = state;
        if (HlSoundIds.isThin(state)) {
            surface = player.level().getBlockState(pos.below());
        }
        play(player, stepFor(surface), 0.35F);
    }

    public static void playSwim(LocalPlayer player) {
        play(player, STEP_SWIM, 0.35F);
    }

    static SoundEvent stepFor(BlockState state) {
        return switch (HlSoundIds.stepFolder(state)) {
            case "step/ladder" -> STEP_LADDER;
            case "step/bars" -> STEP_BARS;
            case "step/metal" -> STEP_METAL;
            case "step/ceramic" -> STEP_CERAMIC;
            case "step/soil" -> STEP_SOIL;
            default -> STEP_DEFAULT;
        };
    }

    // ---- Movement -------------------------------------------------------------------

    public static void playJump(LocalPlayer player) {
        player.playSound(JUMP, 0.5F, 1.0F);
    }

    public static void playLand(LocalPlayer player) {
        player.playSound(LAND, 0.5F, 1.0F);
    }

    // ---- Damage ---------------------------------------------------------------------

    public static void playDeath(LocalPlayer player) {
        player.playSound(DEATH, 1.0F, 1.0F);
    }

    public static void playHurt(LocalPlayer player, boolean fall, boolean drown) {
        SoundEvent event = fall ? HURT_FALL : (drown ? HURT_DROWN : HURT_PAIN);
        play(player, event, 1.0F);
    }

    // ---- Items and UI ----------------------------------------------------------------

    /** Right-click (PKM) action sound. */
    public static void playAction() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.playSound(ACTION, 0.6F, 1.0F);
        }
    }

    /** Sword swing: a hit sound if the swing connected with an entity, otherwise the miss sound. */
    public static void playSwordSwing(LocalPlayer player, boolean hitEntity) {
        play(player, hitEntity ? SWORD_HIT : SWORD_MISS, 0.7F);
    }

    public static void playBowShoot(LocalPlayer player) {
        player.playSound(BOW_SHOOT, 0.6F, 1.0F);
    }

    /** Matches by item id (minecraft:iron_sword, minecraft:diamond_sword, ...), not by class. */
    public static boolean holdingSword(LocalPlayer player) {
        return itemPath(player.getMainHandItem().getItem()).endsWith("_sword");
    }

    public static boolean holdingBow(Player player) {
        String path = itemPath(player.getUseItem().getItem());
        return path.equals("bow") || path.equals("crossbow");
    }

    private static String itemPath(Item item) {
        var key = BuiltInRegistries.ITEM.getKey(item);
        return key == null ? "" : key.getPath();
    }

    // ---- Helpers ---------------------------------------------------------------------

    private static void play(LocalPlayer player, SoundEvent event, float volume) {
        float pitch = 0.95F + player.getRandom().nextFloat() * 0.1F;
        player.playSound(event, volume, pitch);
    }
}
