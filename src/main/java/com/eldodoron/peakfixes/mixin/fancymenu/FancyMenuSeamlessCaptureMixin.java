package com.eldodoron.peakfixes.mixin.fancymenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Increases the interval between FancyMenu's synchronous {@code glGetTexImage} seamless
 * world loading screenshot captures from 1s to 15s to reduce GPU pipeline stalls during play.
 */
@Mixin(targets = "de.keksuccino.fancymenu.customization.global.SeamlessWorldLoadingHandler", remap = false)
public abstract class FancyMenuSeamlessCaptureMixin {
    @ModifyConstant(method = "captureFrameIfNeeded", constant = @Constant(longValue = 1000L), remap = false)
    private static long peakFixes$throttleSeamlessCaptureInterval(long original) {
        return 15000L;
    }
}
