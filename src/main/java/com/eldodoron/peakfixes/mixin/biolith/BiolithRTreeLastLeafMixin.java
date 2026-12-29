package com.eldodoron.peakfixes.mixin.biolith;

import com.eldodoron.peakfixes.compat.PeakClimateRTree;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Exposes {@code Climate.RTree.lastResult.get()} so {@code BiolithFastSearchHelper}
 * can reuse the exact leaf located by vanilla's allocation-free {@code search()}.
 */
@Mixin(targets = "net.minecraft.world.level.biome.Climate$RTree")
public abstract class BiolithRTreeLastLeafMixin implements PeakClimateRTree {
    @Shadow
    @Final
    private ThreadLocal<?> lastResult;

    @Override
    public Object peakFixes$getLastLeaf() {
        return this.lastResult.get();
    }
}
