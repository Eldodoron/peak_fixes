package com.eldodoron.peakfixes.mixin.alexscaves;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Replaces the synchronized {@code ACWorldSeedHolder.setSeed(long)} monitor with a
 * lock-free equality guard so repeated {@code WorldOptions.seed()} calls do not contend
 * on a global lock or invalidate the cache line across server, client, and worldgen threads.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder", remap = false)
public abstract class AlexsCavesLockfreeSeedMixin {
    @Shadow(remap = false)
    private static volatile long worldSeed;

    @Shadow(remap = false)
    private static volatile boolean initialized;

    /**
     * @author eldodoron
     * @reason Remove global synchronized monitor and skip redundant volatile writes when the seed is unchanged.
     */
    @Overwrite(remap = false)
    public static void setSeed(long seed) {
        if (initialized && worldSeed == seed) {
            return;
        }
        worldSeed = seed;
        initialized = true;
    }
}
