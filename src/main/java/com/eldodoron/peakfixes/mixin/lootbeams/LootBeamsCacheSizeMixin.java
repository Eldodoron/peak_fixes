package com.eldodoron.peakfixes.mixin.lootbeams;

import me.clefal.lootbeams.data.lbitementity.LBItemEntityCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Raises {@code LBItemEntityCache}'s maximum LRU size from 200 to 4096 entries to prevent
 * constant cache eviction and recomputation when more than 200 distinct item stacks are on the ground.
 */
@Mixin(value = LBItemEntityCache.class, remap = false)
public abstract class LootBeamsCacheSizeMixin {
    private static final long MIN_CACHE_SIZE = 4096L;

    @ModifyArg(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/cache/CacheBuilder;maximumSize(J)Lcom/google/common/cache/CacheBuilder;"
            ),
            index = 0
    )
    private static long peakFixes$expandCacheSize(long originalSize) {
        return Math.max(originalSize, MIN_CACHE_SIZE);
    }
}
