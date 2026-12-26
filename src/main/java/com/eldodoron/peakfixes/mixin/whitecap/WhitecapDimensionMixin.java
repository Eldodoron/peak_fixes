package com.eldodoron.peakfixes.mixin.whitecap;

import dev.fallingcloud.whitecap.Whitecap;
import dev.fallingcloud.whitecap.WhitecapConfig;
import dev.fallingcloud.whitecap.render.WhitecapRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stands Whitecap down outside the Overworld when {@code oceanOnly} is enabled
 * and no manual wave test is running, preventing frame and tick work in dimensions
 * without oceans (such as the Nether or Twilight Forest).
 */
@Mixin(value = Whitecap.class, remap = false)
public abstract class WhitecapDimensionMixin {
    @Inject(method = "standingDown", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$skipNonOceanDims(CallbackInfoReturnable<Boolean> cir) {
        if (WhitecapRenderer.INSTANCE.testing()) {
            return;
        }
        WhitecapConfig cfg = WhitecapConfig.get();
        if (cfg == null || !cfg.oceanOnly) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null && !Level.OVERWORLD.equals(mc.level.dimension())) {
            cir.setReturnValue(true);
        }
    }
}
