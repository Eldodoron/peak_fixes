package com.eldodoron.peakfixes.mixin.dh;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Releases cached {@code ClientBlockStateColorCache_neoforge} entries holding strong
 * back-references to {@code ClientLevelWrapper_neoforge} when a level unloads.
 */
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.world.ClientLevelWrapper_neoforge", remap = false)
public abstract class DhClientLevelWrapperUnloadMixin {
    @Shadow(remap = false)
    public abstract void clearBlockColorCache();

    @Inject(method = "onUnload", at = @At("TAIL"), remap = false)
    private void peakFixes$clearColorCacheOnUnload(CallbackInfo ci) {
        this.clearBlockColorCache();
    }
}
