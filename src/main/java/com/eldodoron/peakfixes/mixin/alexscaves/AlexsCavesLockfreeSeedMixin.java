package com.eldodoron.peakfixes.mixin.alexscaves;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Replaces the synchronized monitors on {@code ACWorldSeedHolder.setSeed(long)} and
 * {@code setDimension(ResourceKey)} with lock-free equality guards so repeated calls
 * do not contend on a global lock or invalidate cache lines across server, client,
 * and worldgen threads.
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

    /**
     * @author eldodoron
     * @reason Remove global synchronized monitor and skip redundant volatile and ThreadLocal writes when the dimension is unchanged.
     */
    @Overwrite(remap = false)
    public static void setDimension(ResourceKey<Level> dimension) {
        if (currentDimension != dimension) {
            currentDimension = dimension;
        }
        if (threadDimension.get() != dimension) {
            threadDimension.set(dimension);
        }
    }
}
