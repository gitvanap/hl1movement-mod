package com.example.hlmovement.server;

import com.example.hlmovement.HlSoundIds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server part. Client sounds are heard only by the player who makes them, so the server
 * repeats the footsteps and the death sound to every other player.
 * The player who caused the sound is excluded, because they already hear it locally.
 */
public final class HlServer {
    /** Blocks walked per footstep. */
    private static final double STEP_DISTANCE = 0.6;

    private static final Map<UUID, Vec3> lastPos = new HashMap<>();
    private static final Map<UUID, Double> stepDist = new HashMap<>();
    private static final Map<String, SoundEvent> events = new HashMap<>();

    private HlServer() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HlServer::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register(HlServer::afterDeath);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tickPlayer(player);
        }
    }

    private static void tickPlayer(ServerPlayer player) {
        UUID id = player.getUUID();
        Vec3 pos = player.position();
        Vec3 prev = lastPos.put(id, pos);
        if (prev == null || !player.onGround() || player.isInWater() || player.isPassenger()
                || player.onClimbable() || player.getAbilities().flying || player.isSpectator()) {
            stepDist.remove(id);
            return;
        }

        double acc = stepDist.getOrDefault(id, 0.0) + Math.hypot(pos.x - prev.x, pos.z - prev.z);
        if (acc < STEP_DISTANCE) {
            stepDist.put(id, acc);
            return;
        }
        stepDist.put(id, 0.0);

        ServerLevel level = (ServerLevel) player.level();
        BlockPos feet = BlockPos.containing(pos.x, pos.y - 0.2, pos.z);
        BlockState state = level.getBlockState(feet);
        if (HlSoundIds.isThin(state)) {
            state = level.getBlockState(feet.below());
        }
        float pitch = 0.95F + level.getRandom().nextFloat() * 0.1F;
        level.playSound(player, pos.x, pos.y, pos.z, event(HlSoundIds.stepFolder(state)),
                SoundSource.PLAYERS, 0.35F, pitch);
    }

    private static void afterDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            ServerLevel level = (ServerLevel) player.level();
            level.playSound(player, player.getX(), player.getY(), player.getZ(),
                    event(HlSoundIds.DEATH), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static SoundEvent event(String path) {
        return events.computeIfAbsent(path, p -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(HlSoundIds.MOD_ID, p)));
    }
}
