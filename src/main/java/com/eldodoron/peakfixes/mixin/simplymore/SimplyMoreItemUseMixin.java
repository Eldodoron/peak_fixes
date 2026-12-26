package com.eldodoron.peakfixes.mixin.simplymore;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

/**
 * Skips per-tick {@code HashMap} and {@code Usage} allocations in Simply More's
 * {@code PlayerItemUseManager.tick} when no players are tracked or actively using an item.
 */
@Mixin(targets = "net.rosemarythyme.simplymore.world.PlayerItemUseManager", remap = false)
public abstract class SimplyMoreItemUseMixin {
    @Shadow(remap = false)
    private static Map<?, ?> CACHE;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$skipWhenIdle(MinecraftServer server, CallbackInfo ci) {
        if (CACHE == null || !CACHE.isEmpty()) {
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        int size = players.size();
        for (int i = 0; i < size; i++) {
            if (players.get(i).isUsingItem()) {
                return;
            }
        }
        ci.cancel();
    }
}
