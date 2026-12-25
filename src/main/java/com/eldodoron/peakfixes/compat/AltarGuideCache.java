package com.eldodoron.peakfixes.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.function.Predicate;

/**
 * Throttled, chunk-section palette-pruned cache for Remnant Bosses'
 * {@code AltarPlacementGuideRenderer.findNearestIncompleteAltar}.
 */
public final class AltarGuideCache {
    private static final int HORIZONTAL_RANGE = 24;
    private static final int VERTICAL_RANGE = 6;
    private static final long RESCAN_INTERVAL_TICKS = 10L;
    private static final int RESCAN_MOVE_DIST_SQ = 16;

    private static WeakReference<Level> lastLevelRef = new WeakReference<>(null);
    private static long lastScanGameTime = Long.MIN_VALUE;
    private static int lastPlayerX;
    private static int lastPlayerY;
    private static int lastPlayerZ;
    private static BlockPos cachedAltar;

    private static volatile boolean blocksResolved = false;
    private static Block altarBlock;
    private static Block pedestalBlock;
    private static Predicate<BlockState> altarPredicate;

    private AltarGuideCache() {}

    public static boolean isAvailable() {
        if (blocksResolved) {
            return true;
        }
        try {
            Class<?> modBlocks = Class.forName("com.nightbeam.remnants.init.ModBlocks");
            Field altarField = modBlocks.getField("ANCIENT_ALTAR");
            Field pedestalField = modBlocks.getField("ANCIENT_PEDESTAL");
            Object altarHolder = altarField.get(null);
            Object pedestalHolder = pedestalField.get(null);
            if (!(altarHolder instanceof DeferredHolder<?, ?> a) || !(pedestalHolder instanceof DeferredHolder<?, ?> p)) {
                return false;
            }
            Object aVal = a.get();
            Object pVal = p.get();
            if (!(aVal instanceof Block aBlock) || !(pVal instanceof Block pBlock)) {
                return false;
            }
            altarBlock = aBlock;
            pedestalBlock = pBlock;
            altarPredicate = state -> state.getBlock() == aBlock;
            blocksResolved = true;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void clear() {
        lastLevelRef = new WeakReference<>(null);
        lastScanGameTime = Long.MIN_VALUE;
        cachedAltar = null;
    }

    public static BlockPos findNearestIncompleteAltar(Level level, BlockPos playerPos) {
        if (!isAvailable()) {
            return null;
        }

        long gameTime = level.getGameTime();
        int px = playerPos.getX();
        int py = playerPos.getY();
        int pz = playerPos.getZ();

        if (lastLevelRef.get() == level) {
            boolean cachedStillValid = true;
            if (cachedAltar != null) {
                boolean inRange = Math.abs(cachedAltar.getX() - px) <= HORIZONTAL_RANGE
                        && Math.abs(cachedAltar.getY() - py) <= VERTICAL_RANGE
                        && Math.abs(cachedAltar.getZ() - pz) <= HORIZONTAL_RANGE;
                if (!inRange
                        || level.getBlockState(cachedAltar).getBlock() != altarBlock
                        || isLayoutComplete(level, cachedAltar)) {
                    cachedAltar = null;
                    cachedStillValid = false;
                }
            }

            if (cachedStillValid) {
                int dx = px - lastPlayerX;
                int dy = py - lastPlayerY;
                int dz = pz - lastPlayerZ;
                if (gameTime >= lastScanGameTime
                        && (gameTime - lastScanGameTime) < RESCAN_INTERVAL_TICKS
                        && (dx * dx + dy * dy + dz * dz) < RESCAN_MOVE_DIST_SQ) {
                    return cachedAltar;
                }
            }
        }

        int minX = px - HORIZONTAL_RANGE;
        int maxX = px + HORIZONTAL_RANGE;
        int minZ = pz - HORIZONTAL_RANGE;
        int maxZ = pz + HORIZONTAL_RANGE;
        int minY = Math.max(level.getMinBuildHeight(), py - VERTICAL_RANGE);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, py + VERTICAL_RANGE);

        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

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
                    if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(altarPredicate)) {
                        continue;
                    }
                    int secBaseY = chunk.getSectionYFromSectionIndex(si) << 4;
                    int ly0 = Math.max(0, minY - secBaseY);
                    int ly1 = Math.min(15, maxY - secBaseY);

                    for (int ly = ly0; ly <= ly1; ly++) {
                        int wy = secBaseY + ly;
                        for (int lz = lz0; lz <= lz1; lz++) {
                            int wz = chunkBaseZ + lz;
                            for (int lx = lx0; lx <= lx1; lx++) {
                                if (sec.getBlockState(lx, ly, lz).getBlock() != altarBlock) {
                                    continue;
                                }
                                cursor.set(chunkBaseX + lx, wy, wz);
                                if (isLayoutComplete(level, cursor)) {
                                    continue;
                                }
                                double distSq = cursor.distSqr(playerPos);
                                if (distSq < bestDistSq) {
                                    bestDistSq = distSq;
                                    best = cursor.immutable();
                                }
                            }
                        }
                    }
                }
            }
        }

        lastLevelRef = new WeakReference<>(level);
        lastScanGameTime = gameTime;
        lastPlayerX = px;
        lastPlayerY = py;
        lastPlayerZ = pz;
        cachedAltar = best;
        return best;
    }

    private static boolean isLayoutComplete(Level level, BlockPos altarPos) {
        return level.getBlockState(altarPos.offset(3, 0, 0)).getBlock() == pedestalBlock
                && level.getBlockState(altarPos.offset(-3, 0, 0)).getBlock() == pedestalBlock
                && level.getBlockState(altarPos.offset(0, 0, 3)).getBlock() == pedestalBlock
                && level.getBlockState(altarPos.offset(0, 0, -3)).getBlock() == pedestalBlock;
    }
}
