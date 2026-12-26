package com.eldodoron.peakfixes.mixin.northstar;

import com.eldodoron.peakfixes.compat.NorthstarPunchyCompat;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips Northstar's static first-person space suit arm overlay when Punchy is actively
 * rendering animated first-person armor arms, avoiding two overlapping hands.
 */
@Mixin(targets = "com.lightning.northstar.client.renderer.armor.SpaceSuitFirstPersonRenderer", remap = false)
public abstract class NorthstarSpaceSuitArmMixin {
    @Inject(method = "onRenderPlayerHand", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$skipDuplicateWhenPunchyRendersArmorArms(RenderArmEvent event, CallbackInfo ci) {
        if (NorthstarPunchyCompat.isPunchyArmorArmsActive()) {
            ci.cancel();
        }
    }
}
