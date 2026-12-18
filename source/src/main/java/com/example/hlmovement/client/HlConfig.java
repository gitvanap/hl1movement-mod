package com.example.hlmovement.client;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Settings in config/hlmovement.properties. Created with defaults on first launch.
 * Any read or write error leaves the defaults in place, so the game still starts.
 */
public final class HlConfig {
    private static final String DEFAULTS = """
            # HL Movement settings
            # camera_shake: view sway while walking and on damage (true or false)
            camera_shake=false
            """;

    private static boolean cameraShake = false;

    private HlConfig() {
    }

    public static void load() {
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("hlmovement.properties");
            if (!Files.exists(file)) {
                Files.writeString(file, DEFAULTS);
            }
            Properties props = new Properties();
            try (var in = Files.newInputStream(file)) {
                props.load(in);
            }
            cameraShake = Boolean.parseBoolean(props.getProperty("camera_shake", "false").trim());
        } catch (Exception e) {
            cameraShake = false;
        }
    }

    public static boolean cameraShake() {
        return cameraShake;
    }

    private static boolean applyLogged = false;

    /** True only the first time it is called. Used to log once that the camera hook runs. */
    public static boolean firstCameraApply() {
        if (applyLogged) {
            return false;
        }
        applyLogged = true;
        return true;
    }
}
