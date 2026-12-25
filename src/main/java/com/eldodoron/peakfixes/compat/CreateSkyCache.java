package com.eldodoron.peakfixes.compat;

/**
 * Epoch tracker for invalidating Create: Sky's cached {@code BlockState} ray-stop lookups
 * on client level unload or disconnect.
 */
public final class CreateSkyCache {
    private static volatile int epoch = 0;

    private CreateSkyCache() {}

    public static int getEpoch() {
        return epoch;
    }

    public static void invalidate() {
        epoch++;
    }
}
