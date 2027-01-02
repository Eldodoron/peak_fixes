package com.eldodoron.peakfixes.mixin.meridian;

import com.eldodoron.peakfixes.compat.MeridianStructurifyCompat;
import com.leclowndu93150.meridian.api.terrain.StructureInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Applies Structurify global disable, per-structure disable, and distance from
 * world center checks before Meridian builds distant structure geometry.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.ajm", remap = false)
public abstract class MeridianStructureFilterMixin {
    @Inject(
            method = "a(Lcom/leclowndu93150/meridian/api/terrain/StructureInfo;IIILjava/util/function/BooleanSupplier;)Ljava/util/Optional;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$applyStructurifyStructureFilters(
            StructureInfo info,
            int structureIndex,
            int chunkX,
            int chunkZ,
            BooleanSupplier cancelled,
            CallbackInfoReturnable<Optional<?>> cir
    ) {
        if (info != null && !MeridianStructurifyCompat.isStructureAllowed(info.id(), chunkX, chunkZ)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
