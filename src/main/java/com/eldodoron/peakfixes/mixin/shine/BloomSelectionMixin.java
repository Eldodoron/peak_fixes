package com.eldodoron.peakfixes.mixin.shine;

import com.bloom.client.config.BloomConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits Shine bloom source strength lookups when bloom is disabled in config.
 */
@Mixin(targets = "com.bloom.client.selection.BloomSelection", remap = false)
public abstract class BloomSelectionMixin {
    @Inject(
            method = {
                    "getBlockSourceStrength",
                    "getFluidSourceStrength",
                    "getEntityTextureSourceStrength",
                    "getParticleSourceStrength"
            },
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$skipWhenBloomDisabled(CallbackInfoReturnable<Double> cir) {
        BloomConfig.Data data = BloomConfig.get();
        if (data != null && !data.enabled) {
            cir.setReturnValue(0.0D);
        }
    }
}
