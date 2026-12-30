package com.eldodoron.peakfixes.mixin.alexscaves;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.Unique;

/**
 * Replaces the unconditional synchronized monitors on {@code ACWorldSeedHolder.setSeed(long)}
 * and {@code setDimension(ResourceKey)} with lock-free equality fast paths while synchronizing
 * slow-path writes on the same class monitor used by upstream {@code reset()}.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder", remap = false)
public abstract class AlexsCavesLockfreeSeedMixin {
    @Shadow(remap = false)
    private static volatile long worldSeed;

    @Shadow(remap = false)
    private static volatile boolean initialized;

    @Shadow(remap = false)
    private static volatile ResourceKey<Level> currentDimension;

    @Shadow(remap = false)
    @Final
    private static ThreadLocal<ResourceKey<Level>> threadDimension;

    /**
     * @author eldodoron
     * @reason Skip monitor acquisition when the seed is already initialized to the same value, and synchronize mutations with reset().
     */
    @Overwrite(remap = false)
    public static void setSeed(long seed) {
        if (initialized && worldSeed == seed) {
            return;
        }
        peakFixes$setSeedLocked(seed);
    }

    @Unique
    private static synchronized void peakFixes$setSeedLocked(long seed) {
        if (initialized && worldSeed == seed) {
            return;
        }
        worldSeed = seed;
        initialized = true;
    }

    /**
     * @author eldodoron
     * @reason Skip redundant volatile writes when unchanged, and synchronize shared dimension updates with reset().
     */
    @Overwrite(remap = false)
    public static void setDimension(ResourceKey<Level> dimension) {
        if (threadDimension.get() != dimension) {
            threadDimension.set(dimension);
        }
        if (currentDimension != dimension) {
            peakFixes$setDimensionLocked(dimension);
        }
    }

    @Unique
    private static synchronized void peakFixes$setDimensionLocked(ResourceKey<Level> dimension) {
        if (currentDimension != dimension) {
            currentDimension = dimension;
        }
    }
}
