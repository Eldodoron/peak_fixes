package com.eldodoron.peakfixes.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-chunk cache indicating whether an Alex's Caves attracting or repelling magnet POI
 * exists within a 3x3 chunk neighborhood (at any Y height). Invalidated immediately on
 * matching POI add/remove and bounded by a 40-tick TTL fallback.
 */
public final class AlexsCavesMagnetCache {
    private static final ResourceLocation ATTRACTING_ID =
            ResourceLocation.fromNamespaceAndPath("alexscaves", "attracting_magnets");
    private static final ResourceLocation REPELLING_ID =
            ResourceLocation.fromNamespaceAndPath("alexscaves", "repelling_magnets");
    private static final long TTL_TICKS = 40L;

    // Signed packed expiry: positive = known empty until tick |v|, negative = known present until tick |v|.
    private static final Map<PoiManager, ConcurrentHashMap<Long, Long>> CACHE = new ConcurrentHashMap<>();

    private AlexsCavesMagnetCache() {}

    public static void register() {
        NeoForge.EVENT_BUS.register(AlexsCavesMagnetCache.class);
    }

    public static boolean isMagnetPoi(Holder<PoiType> holder) {
        if (holder == null) {
            return false;
        }
        return holder.unwrapKey()
                .map(key -> {
                    ResourceLocation loc = key.location();
                    return ATTRACTING_ID.equals(loc) || REPELLING_ID.equals(loc);
                })
                .orElse(false);
    }

    /**
     * Returns {@code true} when the 3x3 chunk neighborhood around {@code pos} is verified to
     * contain zero Alex's Caves attracting or repelling magnet POIs.
     */
    public static boolean isConfirmedNoMagnets(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        PoiManager pm = level.getPoiManager();
        ConcurrentHashMap<Long, Long> map = CACHE.computeIfAbsent(pm, k -> new ConcurrentHashMap<>());
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        long key = ChunkPos.asLong(cx, cz);
        long now = level.getGameTime();

        Long cached = map.get(key);
        if (cached != null) {
            long expiry = Math.abs(cached);
            if (now <= expiry && now >= expiry - TTL_TICKS) {
                return cached > 0L;
            }
        }

        boolean found = false;
        for (int dx = -1; dx <= 1 && !found; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos cp = new ChunkPos(cx + dx, cz + dz);
                if (pm.getInChunk(AlexsCavesMagnetCache::isMagnetPoi, cp, PoiManager.Occupancy.ANY).findAny().isPresent()) {
                    found = true;
                    break;
                }
            }
        }

        if (map.size() > 8192) {
            map.clear();
        }
        long expiry = Math.max(1L, now + TTL_TICKS);
        map.put(key, found ? -expiry : expiry);
        return !found;
    }

    public static void invalidateAround(PoiManager poiManager, BlockPos pos) {
        if (poiManager == null || pos == null) {
            return;
        }
        ConcurrentHashMap<Long, Long> map = CACHE.get(poiManager);
        if (map == null || map.isEmpty()) {
            return;
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                map.remove(ChunkPos.asLong(cx + dx, cz + dz));
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            CACHE.remove(serverLevel.getPoiManager());
        }
    }
}
