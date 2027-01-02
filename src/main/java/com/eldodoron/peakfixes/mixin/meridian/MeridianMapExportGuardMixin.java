package com.eldodoron.peakfixes.mixin.meridian;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Guards Meridian's worldgen object-graph comparator against maps whose
 * entrySet() throws UnsupportedOperationException (such as ModernFix's
 * ItemMesherMap), allowing multiplayer worldgen export to continue.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.aqi", remap = false)
public abstract class MeridianMapExportGuardMixin {
    @Inject(
            method = "a(Ljava/util/Map;Ljava/util/Map;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$guardUnsupportedMapEntrySet(
            Map<?, ?> left,
            Map<?, ?> right,
            CallbackInfoReturnable<Boolean> cir
    ) {
        try {
            left.size();
            right.size();
            left.entrySet();
        } catch (UnsupportedOperationException e) {
            cir.setReturnValue(false);
        }
    }
}
