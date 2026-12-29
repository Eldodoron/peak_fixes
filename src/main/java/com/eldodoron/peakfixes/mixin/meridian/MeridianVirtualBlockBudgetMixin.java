package com.eldodoron.peakfixes.mixin.meridian;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises Meridian's virtual structure block budget from 524,288 to 2,097,152
 * blocks so large structures render completely in distant terrain.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.abn", remap = false)
public abstract class MeridianVirtualBlockBudgetMixin {
    @ModifyConstant(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            constant = @Constant(intValue = 524288)
    )
    private int peakFixes$raiseVirtualBlockBudget(int original) {
        return 2_097_152;
    }
}
