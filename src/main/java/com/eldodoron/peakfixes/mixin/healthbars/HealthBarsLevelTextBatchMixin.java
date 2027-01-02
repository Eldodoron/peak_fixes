package com.eldodoron.peakfixes.mixin.healthbars;

import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Skips per-string GuiGraphics.flush() inside HealthBars' in-level
 * CustomGuiGraphics.drawString overloads so text draws batch across entities
 * instead of forcing BatchableBufferSource.endBatch() on every label.
 */
@Mixin(targets = "fuzs.healthbars.client.gui.CustomGuiGraphics", remap = false)
public abstract class HealthBarsLevelTextBatchMixin {
    @Redirect(
            method = {
                    "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
                    "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lfuzs/healthbars/client/gui/CustomGuiGraphics;flush()V"
            ),
            require = 0
    )
    private void peakFixes$skipPerStringFlush(@Coerce GuiGraphics instance) {
        // Deferred to the shared level MultiBufferSource.endBatch() pass after entity rendering.
    }
}
