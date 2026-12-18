package com.example.hlmovement.mixin;

import com.example.hlmovement.client.HlSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    /** Left-click with a sword: hit or miss sound, only when the attack is fully charged. */
    @Inject(method = "startAttack", at = @At("HEAD"), require = 0)
    private void hlmovement$swordSound(CallbackInfoReturnable<Boolean> cir) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        if (!HlSounds.holdingSword(player)) {
            return;
        }
        boolean hitEntity = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY;
        HlSounds.playSwordSwing(player, hitEntity);
    }
}
