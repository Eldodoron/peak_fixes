package com.eldodoron.peakfixes.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.function.Predicate;

/**
 * Shared non-loading, build-height-guarded, chunk-section palette-pruned scan
 * for Hollowmarch obelisk proximity checks.
 */
public final class HollowmarchObeliskHelper {
    private HollowmarchObeliskHelper() {}

    public static boolean isBlockClassInRadius(
            Level level,
            Player player,
            int radius,
            Class<?> obeliskClass,
            Predicate<BlockState> predicate
    ) {
        if (level == null || player == null || radius < 0) {
            return false;
        }

        BlockPos center = player.blockPosition();
        int px = center.getX();
        int py = center.getY();
        int pz = center.getZ();

        int minY = Math.max(level.getMinBuildHeight(), py - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, py + radius);
        if (minY > maxY) {
            return false;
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
                    if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(predicate)) {
                        continue;
                    }
                    int secBaseY = chunk.getSectionYFromSectionIndex(si) << 4;
                    int ly0 = Math.max(0, minY - secBaseY);
                    int ly1 = Math.min(15, maxY - secBaseY);

                    for (int ly = ly0; ly <= ly1; ly++) {
                        for (int lz = lz0; lz <= lz1; lz++) {
                            for (int lx = lx0; lx <= lx1; lx++) {
                                if (obeliskClass.isInstance(sec.getBlockState(lx, ly, lz).getBlock())) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }

        return false;
    }
}
