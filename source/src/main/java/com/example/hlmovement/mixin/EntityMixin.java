package com.example.hlmovement.mixin;

import com.example.hlmovement.client.HlSounds;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    /** Footsteps: replaces the vanilla step sound with a random sound from the block's folder. */
    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true, require = 0)
    private void hlmovement$stepSound(BlockPos pos, BlockState state, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof LocalPlayer) {
            HlSounds.playStep((LocalPlayer) self, pos, state);
            ci.cancel();
        }
    }

    /** Wading and swimming in water: uses the HL "wade" sounds. */
    @Inject(method = "playSwimSound", at = @At("HEAD"), cancellable = true, require = 0)
    private void hlmovement$swimSound(float volume, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof LocalPlayer) {
            // Only silence the vanilla swim sound. HlMovement.updateEffects plays the HL one.
            ci.cancel();
        }
    }
}
