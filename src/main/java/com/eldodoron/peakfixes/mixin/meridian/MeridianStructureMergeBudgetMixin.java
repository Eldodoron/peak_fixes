package com.eldodoron.peakfixes.mixin.meridian;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Aligns Meridian's structure terrain-merge budgets with the raised virtual
 * block budget so large structures complete terrain merging without errors.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.oi", remap = false)
public abstract class MeridianStructureMergeBudgetMixin {
    @ModifyConstant(
            method = "a(IIILcom/leclowndu93150/meridian/obf/aad;Lcom/leclowndu93150/meridian/obf/ok;Lcom/leclowndu93150/meridian/obf/oh;)Lcom/leclowndu93150/meridian/obf/od;",
            constant = @Constant(intValue = 524288)
    )
    private static int peakFixes$raiseMergeBlockBudget(int original) {
        return 2_097_152;
    }

    @ModifyConstant(
            method = "a(IIILcom/leclowndu93150/meridian/obf/aad;Lcom/leclowndu93150/meridian/obf/ok;Lcom/leclowndu93150/meridian/obf/oh;)Lcom/leclowndu93150/meridian/obf/od;",
            constant = @Constant(intValue = 4194304)
    )
    private static int peakFixes$raiseMergeVolumeBudget(int original) {
        return 16_777_216;
    }

    @ModifyConstant(
            method = "a(IIILcom/leclowndu93150/meridian/obf/aad;Lcom/leclowndu93150/meridian/obf/ok;Lcom/leclowndu93150/meridian/obf/oh;)Lcom/leclowndu93150/meridian/obf/od;",
            constant = @Constant(intValue = 65536)
    )
    private static int peakFixes$raiseMergeColumnBudget(int original) {
        return 131_072;
    }
}
