package com.eldodoron.peakfixes.mixin.hollowmarch;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Replaces Hollowmarch's chunk-loading {@code SeaObeliskLogic.isPlayerInRadius} scan with a
 * non-loading, build-height-guarded, chunk-section palette-pruned check.
 */
@Mixin(targets = "com.overyourhead.hollowmarch.common.block.obelisk.SeaObeliskBlock$SeaObeliskLogic", remap = false)
public abstract class HollowmarchSeaObeliskMixin {
    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$failed = false;

    @Unique
    private static Class<?> peakFixes$obeliskClass;

    @Unique
    private static Predicate<BlockState> peakFixes$obeliskPredicate;

    @Inject(method = "isPlayerInRadius", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$nonLoadingPaletteScan(Level level, Player player, int radius, CallbackInfoReturnable<Boolean> cir) {
        if (peakFixes$failed) {
            return;
        }
        if (level == null || player == null || radius < 0) {
            cir.setReturnValue(false);
            return;
        }
        if (!peakFixes$resolved && !peakFixes$resolve()) {
            return;
        }

        BlockPos center = player.blockPosition();
        int px = center.getX();
        int py = center.getY();
        int pz = center.getZ();

        int minY = Math.max(level.getMinBuildHeight(), py - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, py + radius);
        if (minY > maxY) {
            cir.setReturnValue(false);
            return;
        }

        int minX = px - radius;
        int maxX = px + radius;
        int minZ = pz - radius;
        int maxZ = pz + radius;

        int minCx = minX >> 4;
        int maxCx = maxX >> 4;
        int minCz = minZ >> 4;
        int maxCz = maxZ >> 4;

        for (int cx = minCx; cx <= maxCx; cx++) {
            int chunkBaseX = cx << 4;
            int lx0 = Math.max(0, minX - chunkBaseX);
            int lx1 = Math.min(15, maxX - chunkBaseX);
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int minSec = Math.max(0, chunk.getSectionIndex(minY));
                int maxSec = Math.min(sections.length - 1, chunk.getSectionIndex(maxY));
                int chunkBaseZ = cz << 4;
                int lz0 = Math.max(0, minZ - chunkBaseZ);
                int lz1 = Math.min(15, maxZ - chunkBaseZ);

                for (int si = minSec; si <= maxSec; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(peakFixes$obeliskPredicate)) {
                        continue;
                    }
                    int secBaseY = chunk.getSectionYFromSectionIndex(si) << 4;
                    int ly0 = Math.max(0, minY - secBaseY);
                    int ly1 = Math.min(15, maxY - secBaseY);

                    for (int ly = ly0; ly <= ly1; ly++) {
                        for (int lz = lz0; lz <= lz1; lz++) {
                            for (int lx = lx0; lx <= lx1; lx++) {
                                if (peakFixes$obeliskClass.isInstance(sec.getBlockState(lx, ly, lz).getBlock())) {
                                    cir.setReturnValue(true);
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }

        cir.setReturnValue(false);
    }

    @Unique
    private static synchronized boolean peakFixes$resolve() {
        if (peakFixes$resolved) {
            return true;
        }
        if (peakFixes$failed) {
            return false;
        }
        try {
            Class<?> obeliskClass = Class.forName("com.overyourhead.hollowmarch.common.block.obelisk.SeaObeliskBlock");
            peakFixes$obeliskClass = obeliskClass;
            peakFixes$obeliskPredicate = state -> obeliskClass.isInstance(state.getBlock());
            peakFixes$resolved = true;
            return true;
        } catch (Throwable t) {
            peakFixes$failed = true;
            return false;
        }
    }
}
