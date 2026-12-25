package com.eldodoron.peakfixes.mixin.punchy;

import com.eldodoron.peakfixes.compat.PunchyArmLooksCleaner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "punchy.client.api.ArmLooks", remap = false)
public abstract class PunchyArmLooksMixin {
    @Inject(method = "clear", at = @At("RETURN"), remap = false)
    private static void peakFixes$clearDrawReferences(CallbackInfo ci) {
        PunchyArmLooksCleaner.clearDrawRefs();
    }
}
