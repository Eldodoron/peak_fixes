package com.eldodoron.peakfixes.compat;

/**
 * Epoch tracker for invalidating Visuality's cached block emitter lookups
 * on client level unload or disconnect.
 */
public final class VisualityCache {
    private static volatile int epoch = 0;

    private VisualityCache() {}

    public static int getEpoch() {
        return epoch;
    }

    public static void invalidate() {
        epoch++;
    }
}
