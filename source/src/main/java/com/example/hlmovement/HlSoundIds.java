package com.example.hlmovement;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared between client and server: sound folder names and the block-to-surface rules.
 * Nothing here may reference client-only classes, because the dedicated server loads it too.
 */
public final class HlSoundIds {
    public static final String MOD_ID = "hlmovement";
    public static final String DEATH = "death";

    private HlSoundIds() {
    }

    /**
     * Picks a footstep folder from the block. The match is by block id, so it works with
     * modded blocks that have sensible names. Edit this method to change the mapping.
     */
    public static String stepFolder(BlockState state) {
        String id = blockPath(state);

        if (containsAny(id, "ladder", "vine", "scaffolding")) {
            return "step/ladder";
        }
        if (containsAny(id, "iron_bars", "grate", "chain")) {
            return "step/bars";
        }
        if (containsAny(id, "iron_block", "gold_block", "copper", "netherite_block",
                "anvil", "iron_trapdoor", "iron_door")) {
            return "step/metal";
        }
        if (containsAny(id, "terracotta", "quartz", "tile", "concrete", "brick")) {
            return "step/ceramic";
        }
        if (containsAny(id, "dirt", "grass", "gravel", "sand", "mud", "moss", "podzol",
                "farmland", "clay", "mycelium", "rooted", "soul_", "coarse", "snow")) {
            return "step/soil";
        }
        return "step/default";
    }

    /** Thin blocks (carpet, snow layers, pressure plates) take the sound of the block under them. */
    public static boolean isThin(BlockState state) {
        String id = blockPath(state);
        return id.endsWith("carpet") || id.equals("snow") || id.endsWith("pressure_plate");
    }

    public static String blockPath(BlockState state) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key == null ? "" : key.getPath();
    }

    private static boolean containsAny(String id, String... needles) {
        for (String needle : needles) {
            if (id.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
