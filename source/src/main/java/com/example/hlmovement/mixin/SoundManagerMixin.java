package com.example.hlmovement.mixin;

import com.example.hlmovement.client.HlSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops vanilla player sounds before they start. HL sounds use the hlmovement: namespace,
 * so they are not affected.
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {

    /** Vanilla sound ids that HL replaces: player hurt, death, attacks, swimming, falls. */
    private static final String[] BLOCKED_PREFIXES = {
            "minecraft:entity.player.hurt",
            "minecraft:entity.player.death",
            "minecraft:entity.player.attack",
            "minecraft:entity.player.swim",
            "minecraft:entity.player.splash",
            "minecraft:entity.player.small_fall",
            "minecraft:entity.player.big_fall",
            "minecraft:entity.generic.swim",
            "minecraft:entity.generic.splash"
    };

    /** play() returns SoundEngine.PlayResult, so the callback must be CallbackInfoReturnable. */
    @Inject(method = "play", at = @At("HEAD"), cancellable = true, require = 0)
    private void hlmovement$blockVanillaSounds(SoundInstance instance,
                                               CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        String id = String.valueOf(instance.getIdentifier());
        if (id.startsWith("minecraft:entity.arrow.hit")) {
            // An arrow hit plays the HL bow sound instead of the vanilla arrow sound.
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                HlSounds.playBowShoot(player);
            }
            cir.setReturnValue(null);
            cir.cancel();
            return;
        }
        if (isBlocked(id)) {
            // Returning null from a cancelled play(): nothing is started, nothing is logged.
            cir.setReturnValue(null);
            cir.cancel();
        }
    }

    private static boolean isBlocked(String id) {
        // Vanilla footstep sounds: minecraft:block.<material>.step
        if (id.startsWith("minecraft:block.") && id.endsWith(".step")) {
            return true;
        }
        for (String prefix : BLOCKED_PREFIXES) {
            if (id.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
