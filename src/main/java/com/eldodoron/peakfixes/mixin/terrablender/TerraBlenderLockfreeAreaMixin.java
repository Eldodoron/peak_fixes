package com.eldodoron.peakfixes.mixin.terrablender;

import com.eldodoron.peakfixes.compat.TerraBlenderLocalAreaCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import terrablender.worldgen.noise.PixelTransformer;

/**
 * Replaces the shared {@code StampedLock}-guarded cache inside TerraBlender's
 * {@code Area.get(int, int)} with a lock-free thread-local direct-mapped cache.
 * Eliminates cross-thread lock contention and cache-line bouncing across
 * C2ME workers, StreamsReflowing samplers, and Meridian threads.
 */
@Mixin(targets = "terrablender.worldgen.noise.Area", remap = false)
public abstract class TerraBlenderLockfreeAreaMixin {
    @Unique
    private static final int PEAK_MAX_LOCAL_SIZE = 2048;

    @Shadow
    @Final
    private int mask;

    @Shadow
    @Final
    private PixelTransformer operator;

    @Shadow
    protected abstract int hash(long key);

    @Shadow
    protected abstract long key(int x, int z);

    @Unique
    private transient ThreadLocal<TerraBlenderLocalAreaCache> peakFixes$localCache;

    @Inject(method = "<init>(Lterrablender/worldgen/noise/PixelTransformer;I)V", at = @At("TAIL"))
    private void peakFixes$initLocalCache(PixelTransformer operator, int maxCache, CallbackInfo ci) {
        int size = Math.min(this.mask + 1, PEAK_MAX_LOCAL_SIZE);
        if (size < 16) {
            size = 16;
        }
        final int localSize = size;
        this.peakFixes$localCache = ThreadLocal.withInitial(() -> new TerraBlenderLocalAreaCache(localSize));
    }

    /**
     * @author eldodoron
     * @reason Use a lock-free thread-local direct-mapped cache instead of acquiring a shared StampedLock on every biome lookup.
     */
    @Overwrite
    public int get(int x, int z) {
        long k = this.key(x, z);
        ThreadLocal<TerraBlenderLocalAreaCache> tl = this.peakFixes$localCache;
        TerraBlenderLocalAreaCache cache = tl != null ? tl.get() : null;
        if (cache == null) {
            return this.operator.apply(x, z);
        }
        int idx = this.hash(k) & cache.mask;
        long[] keys = cache.keys;
        int[] values = cache.values;
        if (keys[idx] == k) {
            return values[idx];
        }
        int val = this.operator.apply(x, z);
        keys[idx] = k;
        values[idx] = val;
        return val;
    }
}
