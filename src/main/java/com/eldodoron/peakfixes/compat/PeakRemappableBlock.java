package com.eldodoron.peakfixes.compat;

import net.minecraft.world.level.block.Block;

/**
 * Direct field accessor mixed into {@link Block} to avoid IdentityHashMap
 * lookups on every BlockState.getBlock() and Block.defaultBlockState() call
 * inside GnKinetics' GearsRemapper.
 */
public interface PeakRemappableBlock {
    Block peakFixes$getRemappedBlock();

    void peakFixes$setRemappedBlock(Block mapped);
}
