package com.eldodoron.peakfixes.mixin.shine;

import com.eldodoron.peakfixes.compat.ShineBloomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mirrors Shine bloom config updates into {@link ShineBloomState} and rebuilds
 * Sodium/vanilla chunk meshes when bloom is toggled back on.
 */
@Mixin(targets = "com.bloom.client.config.BloomConfig", remap = false)
public abstract class BloomConfigMixin {
    @Inject(method = {"set", "load"}, at = @At("TAIL"), remap = false)
    private static void peakFixes$onBloomConfigUpdated(CallbackInfo ci) {
        ShineBloomState.onConfigUpdated();
    }
}
