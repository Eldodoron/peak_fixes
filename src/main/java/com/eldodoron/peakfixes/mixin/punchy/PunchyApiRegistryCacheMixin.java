package com.eldodoron.peakfixes.mixin.punchy;

import com.eldodoron.peakfixes.punchy.PunchyBlacklistCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Caches ApiRegistry.handLeftToMinecraft results per client tick and hand so repeated
 * per-frame compatibility checks (such as PlayerAnimatorHands and MowziesMobsHands)
 * execute at most once per tick per hand.
 */
@Mixin(targets = "punchy.client.api.ApiRegistry", remap = false)
public abstract class PunchyApiRegistryCacheMixin {
    @Inject(method = "handLeftToMinecraft", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$lookupCachedHandCheck(Object player, boolean mainHand, CallbackInfoReturnable<Boolean> cir) {
        Boolean cached = PunchyBlacklistCache.tryGetHandLeftToMinecraft(player, mainHand);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "handLeftToMinecraft", at = @At("RETURN"))
    private static void peakFixes$storeCachedHandCheck(Object player, boolean mainHand, CallbackInfoReturnable<Boolean> cir) {
        if (cir.isCancelled()) {
            return;
        }
        PunchyBlacklistCache.putHandLeftToMinecraft(player, mainHand, cir.getReturnValueZ());
    }
}
