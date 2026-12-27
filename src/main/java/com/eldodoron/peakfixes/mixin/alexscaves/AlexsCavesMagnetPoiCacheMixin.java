package com.eldodoron.peakfixes.mixin.alexscaves;

import com.eldodoron.peakfixes.compat.AlexsCavesMagnetCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/**
 * Replaces repeated per-entity {@code PoiManager.getInRange} scans in {@code MagnetUtil}
 * with a cached 3x3 chunk check (returning {@code Stream.empty()} when no magnet POIs exist nearby).
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil", remap = false)
public abstract class AlexsCavesMagnetPoiCacheMixin {
    @Inject(
            method = "getNearbyAttractingMagnets(Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerLevel;I)Ljava/util/stream/Stream;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$cacheAttractingMagnets(
            BlockPos pos,
            ServerLevel level,
            int range,
            CallbackInfoReturnable<Stream<BlockPos>> cir
    ) {
        if (range <= 16 && AlexsCavesMagnetCache.isConfirmedNoMagnets(level, pos)) {
            cir.setReturnValue(Stream.empty());
        }
    }

    @Inject(
            method = "getNearbyRepellingMagnets(Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerLevel;I)Ljava/util/stream/Stream;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$cacheRepellingMagnets(
            BlockPos pos,
            ServerLevel level,
            int range,
            CallbackInfoReturnable<Stream<BlockPos>> cir
    ) {
        if (range <= 16 && AlexsCavesMagnetCache.isConfirmedNoMagnets(level, pos)) {
            cir.setReturnValue(Stream.empty());
        }
    }
}
