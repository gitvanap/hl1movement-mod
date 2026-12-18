package com.example.hlmovement.mixin;

import com.example.hlmovement.client.HlMovement;
import com.example.hlmovement.client.HlSounds;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /** Replaces the vanilla walking/falling physics for the local player with HL1 physics. */
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void hlmovement$hlTravel(Vec3 travelVector, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof LocalPlayer)) {
            return;
        }
        LocalPlayer player = (LocalPlayer) self;
        // Runs in water and on ladders too, where the HL physics is off.
        HlMovement.updateEffects(player);
        if (!HlMovement.shouldApply(player)) {
            return;
        }
        HlMovement.travel(player, travelVector);
        ci.cancel();
    }

    /**
     * Vanilla jump adds sprint-jump momentum and uses its own height. The HL jump is
     * handled inside HlMovement.travel, so the vanilla jump is cancelled here.
     */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true, require = 0)
    private void hlmovement$noVanillaJump(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof LocalPlayer && HlMovement.shouldApply((LocalPlayer) self)) {
            ci.cancel();
        }
    }

    /** Hurt sounds: fall, drown or generic pain, from the HL damage folders. */
    @Inject(method = "playHurtSound", at = @At("HEAD"), cancellable = true, require = 0)
    private void hlmovement$hurtSound(DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof LocalPlayer) {
            // Only silence the vanilla hurt sound. HlMovement.updateEffects plays the HL one.
            ci.cancel();
        }
    }
}
