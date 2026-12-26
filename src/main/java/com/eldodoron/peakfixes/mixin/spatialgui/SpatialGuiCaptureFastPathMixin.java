package com.eldodoron.peakfixes.mixin.spatialgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Checks {@code hookedScreen == Minecraft.screen} before Spatial GUI calls
 * {@code SpatialGUIClient.shouldHookScreen(hookedScreen)} on every render pass.
 */
@Mixin(targets = "org.tastytrash.spatialGUI.render.SpatialGUIRenderer", remap = false)
public abstract class SpatialGuiCaptureFastPathMixin {
    @Shadow(remap = false)
    private Screen hookedScreen;

    @Shadow(remap = false)
    private static boolean wasTrue;

    @Shadow(remap = false)
    private Vec3 cameraStartPos;

    @Inject(method = "shouldCapture", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$checkScreenMatchFirst(CallbackInfoReturnable<Boolean> cir) {
        if (this.hookedScreen == null || this.hookedScreen != Minecraft.getInstance().screen) {
            wasTrue = false;
            this.cameraStartPos = null;
            cir.setReturnValue(false);
        }
    }
}
