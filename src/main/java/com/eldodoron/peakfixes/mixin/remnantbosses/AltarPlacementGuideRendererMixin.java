package com.eldodoron.peakfixes.mixin.remnantbosses;

import com.eldodoron.peakfixes.compat.AltarGuideCache;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces Remnant Bosses' per-frame 49x13x49 {@code findNearestIncompleteAltar} scan with a
 * throttled, chunk-section palette-pruned cache.
 */
@Mixin(targets = "com.nightbeam.remnants.client.AltarPlacementGuideRenderer", remap = false)
public abstract class AltarPlacementGuideRendererMixin {
    @Inject(method = "findNearestIncompleteAltar", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$cachedPaletteScan(Level level, BlockPos playerPos, CallbackInfoReturnable<BlockPos> cir) {
        if (AltarGuideCache.isAvailable()) {
            cir.setReturnValue(AltarGuideCache.findNearestIncompleteAltar(level, playerPos));
        }
    }
}
