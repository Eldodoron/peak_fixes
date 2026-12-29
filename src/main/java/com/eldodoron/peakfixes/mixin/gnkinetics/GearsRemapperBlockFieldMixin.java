package com.eldodoron.peakfixes.mixin.gnkinetics;

import com.eldodoron.peakfixes.compat.PeakRemappableBlock;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a direct nullable remap target field to {@link Block} for O(1)
 * remapping inside GnKinetics' {@code GearsRemapper}.
 */
@Mixin(Block.class)
public abstract class GearsRemapperBlockFieldMixin implements PeakRemappableBlock {
    @Unique
    private Block peakFixes$remappedBlock;

    @Override
    public Block peakFixes$getRemappedBlock() {
        return this.peakFixes$remappedBlock;
    }

    @Override
    public void peakFixes$setRemappedBlock(Block mapped) {
        this.peakFixes$remappedBlock = mapped;
    }
}
