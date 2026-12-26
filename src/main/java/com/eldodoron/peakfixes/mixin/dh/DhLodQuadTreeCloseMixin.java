package com.eldodoron.peakfixes.mixin.dh;

import com.eldodoron.peakfixes.compat.DhClientLeakCleaner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears retained {@code LodRenderSection} and tick-holder lists when Distant Horizons
 * finishes closing a {@code LodQuadTree}, so pending worldgen futures cannot pin unloaded
 * {@code ClientLevelWrapper_neoforge} instances.
 */
@Mixin(targets = "com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree", remap = false)
public abstract class DhLodQuadTreeCloseMixin {
    @Inject(method = "lambda$close$0", at = @At("TAIL"), remap = false)
    private void peakFixes$clearRetainedSectionsOnClose(CallbackInfo ci) {
        DhClientLeakCleaner.clearClosedQuadTree(this);
    }
}
