package com.eldodoron.peakfixes.mixin.sable;

import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Short-circuits {@code SubLevelContainer.getPlot} and {@code queryIntersecting} when the
 * level holds zero active sublevels, avoiding plot-bounds math and filter-iterator allocations.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.sublevel.SubLevelContainer", remap = false)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SableEmptyContainerMixin {
    @Shadow(remap = false)
    @Final
    private List allSubLevels;

    @Inject(
            method = "getPlot(II)Ldev/ryanhcode/sable/sublevel/plot/LevelPlot;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$emptyGetPlotCoords(int x, int z, CallbackInfoReturnable cir) {
        if (this.allSubLevels.isEmpty()) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "getPlot(Lnet/minecraft/world/level/ChunkPos;)Ldev/ryanhcode/sable/sublevel/plot/LevelPlot;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$emptyGetPlotPos(ChunkPos pos, CallbackInfoReturnable cir) {
        if (this.allSubLevels.isEmpty()) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "queryIntersecting(Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;)Ljava/lang/Iterable;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$emptyQueryIntersecting(@Coerce Object box, CallbackInfoReturnable cir) {
        if (this.allSubLevels.isEmpty()) {
            cir.setReturnValue(List.of());
        }
    }
}
