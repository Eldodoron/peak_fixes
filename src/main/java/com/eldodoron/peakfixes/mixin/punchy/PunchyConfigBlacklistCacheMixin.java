package com.eldodoron.peakfixes.mixin.punchy;

import com.eldodoron.peakfixes.punchy.PunchyBlacklistCache;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Memoizes PunchyConfig.findBlacklistMatch by Item when TACZ virtual gun keys are not active,
 * and invalidates the cache whenever Punchy settings are loaded or saved.
 */
@Mixin(targets = "punchy.config.PunchyConfig", remap = false)
public abstract class PunchyConfigBlacklistCacheMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private static void peakFixes$invalidateOnLoad(CallbackInfo ci) {
        PunchyBlacklistCache.invalidateAll();
    }

    @Inject(method = "applyAndSave", at = @At("RETURN"))
    private static void peakFixes$invalidateOnSave(CallbackInfo ci) {
        PunchyBlacklistCache.invalidateAll();
    }

    @Inject(method = "findBlacklistMatch", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$lookupCachedBlacklistMatch(ItemStack stack, CallbackInfoReturnable<String> cir) {
        if (stack == null || stack.isEmpty()) {
            cir.setReturnValue(null);
            return;
        }
        String cached = PunchyBlacklistCache.getCachedItemMatch(stack);
        if (cached != null) {
            cir.setReturnValue(cached == PunchyBlacklistCache.NO_MATCH ? null : cached);
        }
    }

    @Inject(method = "findBlacklistMatch", at = @At("RETURN"))
    private static void peakFixes$storeCachedBlacklistMatch(ItemStack stack, CallbackInfoReturnable<String> cir) {
        if (cir.isCancelled()) {
            return;
        }
        PunchyBlacklistCache.putCachedItemMatch(stack, cir.getReturnValue());
    }
}
