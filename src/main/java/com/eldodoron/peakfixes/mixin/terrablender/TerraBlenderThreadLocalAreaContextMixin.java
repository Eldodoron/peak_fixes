package com.eldodoron.peakfixes.mixin.terrablender;

import net.minecraft.util.LinearCongruentialGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Moves TerraBlender {@code AreaContext}'s mutable {@code rval} PRNG state to a
 * {@link ThreadLocal} so concurrent {@code Area.get(int, int)} cache misses under
 * {@link TerraBlenderLockfreeAreaMixin} cannot corrupt each other's random stream.
 */
@Mixin(targets = "terrablender.worldgen.noise.AreaContext", remap = false)
public abstract class TerraBlenderThreadLocalAreaContextMixin {
    @Shadow(remap = false)
    @Final
    private long seed;

    @Unique
    private final ThreadLocal<long[]> peakFixes$rval = ThreadLocal.withInitial(() -> new long[1]);

    /**
     * @author eldodoron
     * @reason Isolate per-thread PRNG state so lock-free Area lookups remain deterministic under concurrency.
     */
    @Overwrite(remap = false)
    public void initRandom(long x, long z) {
        long r = this.seed;
        r = LinearCongruentialGenerator.next(r, x);
        r = LinearCongruentialGenerator.next(r, z);
        r = LinearCongruentialGenerator.next(r, x);
        r = LinearCongruentialGenerator.next(r, z);
        this.peakFixes$rval.get()[0] = r;
    }

    /**
     * @author eldodoron
     * @reason Advance the calling thread's isolated PRNG state without racing other worldgen threads.
     */
    @Overwrite(remap = false)
    public int nextRandom(int bound) {
        long[] box = this.peakFixes$rval.get();
        long r = box[0];
        int result = Math.floorMod(r >> 24, bound);
        box[0] = LinearCongruentialGenerator.next(r, this.seed);
        return result;
    }
}
