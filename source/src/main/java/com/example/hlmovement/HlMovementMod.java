package com.example.hlmovement;

import com.example.hlmovement.server.HlServer;
import net.fabricmc.api.ModInitializer;

/** Common entrypoint. Runs on both the client and the server. */
public final class HlMovementMod implements ModInitializer {
    @Override
    public void onInitialize() {
        HlServer.register();
    }
}
