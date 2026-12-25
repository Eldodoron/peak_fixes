package com.eldodoron.peakfixes.mixin.spatialgui;

import net.neoforged.fml.loading.LoadingModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits Spatial GUI's {@code StackWalker} check for {@code gg.essential.*}
 * when Essential is not installed.
 */
@Mixin(targets = "org.tastytrash.spatialGUI.compat.EssentialCompat", remap = false)
public abstract class SpatialGuiEssentialCompatMixin {
    @Unique
    private static final boolean PEAK_FIXES_HAS_ESSENTIAL =
            LoadingModList.get() != null && LoadingModList.get().getModFileById("essential") != null;

    @Inject(method = "isEssentialCaller", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$skipWhenEssentialAbsent(CallbackInfoReturnable<Boolean> cir) {
        if (!PEAK_FIXES_HAS_ESSENTIAL) {
            cir.setReturnValue(false);
        }
    }
}
