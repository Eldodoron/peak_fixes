package com.eldodoron.peakfixes.compat;

import java.util.Arrays;

/**
 * Thread-local direct-mapped cache backing {@code TerraBlenderLockfreeAreaMixin}.
 * Kept outside the {@code mixin} package so Mixin allows direct references.
 */
public final class TerraBlenderLocalAreaCache {
    public final long[] keys;
    public final int[] values;
    public final int mask;

    public TerraBlenderLocalAreaCache(int size) {
        this.keys = new long[size];
        Arrays.fill(this.keys, Long.MIN_VALUE);
        this.values = new int[size];
        this.mask = size - 1;
    }
}
