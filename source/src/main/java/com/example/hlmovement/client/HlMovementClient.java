package com.example.hlmovement.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HlMovementClient implements ClientModInitializer {
    public static final String MOD_ID = "hlmovement";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        HlConfig.load();
        LOGGER.info("HL Movement loaded: GoldSrc movement and Half-Life sounds are active. Camera shake: {}",
                HlConfig.cameraShake());
    }
}
