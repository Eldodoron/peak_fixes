package com.eldodoron.peakfixes.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Per-level negative chunk cache for Twilight Forest {@code ControlledSpawns} structure checks.
 * Once a chunk is generated, its structure starts are immutable, so chunks verified to have zero
 * {@code ControlledSpawns} starts can skip {@code gatherPotentialSpawns} entirely. Chunks that
 * do overlap a {@code ControlledSpawns} start continue running the original check dynamically so
 * boss defeat ({@code isConquered}) and bounding-box rules stay exact.
 */
public final class TwilightForestSpawnCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final int MAX_ENTRIES_PER_LEVEL = 16384;

    // true = verified zero ControlledSpawns starts; false = has at least one (must run full logic)
    private static final Map<ServerLevel, ConcurrentHashMap<Long, Boolean>> CACHE = new ConcurrentHashMap<>();

    private static volatile Predicate<Structure> isControlledSpawns;
    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;

    private TwilightForestSpawnCache() {}

    public static void register() {
        NeoForge.EVENT_BUS.register(TwilightForestSpawnCache.class);
    }

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> controlledSpawnsClass = Class.forName(
                    "twilightforest.world.components.structures.util.ControlledSpawns");
            isControlledSpawns = controlledSpawnsClass::isInstance;
            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Twilight Forest ControlledSpawns chunk cache: {}", t.toString());
        }
    }

    /**
     * Returns {@code true} if the chunk containing {@code pos} is verified to contain zero
     * {@code ControlledSpawns} structure starts and can safely skip {@code gatherPotentialSpawns}.
     */
    public static boolean isKnownEmpty(ServerLevel level, BlockPos pos) {
        if (disabled || level == null || pos == null) {
            return false;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return false;
            }
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        long key = ChunkPos.asLong(cx, cz);

        ConcurrentHashMap<Long, Boolean> map = CACHE.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
        Boolean cached = map.get(key);
        if (cached != null) {
            return cached;
        }

        // Guard against caching ungenerated chunks.
        if (level.getChunkSource().getChunkNow(cx, cz) == null) {
            return false;
        }

        boolean empty = level.structureManager()
                .startsForStructure(new ChunkPos(cx, cz), isControlledSpawns)
                .isEmpty();
        if (map.size() > MAX_ENTRIES_PER_LEVEL) {
            map.clear();
        }
        map.put(key, empty);
        return empty;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            CACHE.remove(serverLevel);
        }
    }
}
