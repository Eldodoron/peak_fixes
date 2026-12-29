package com.eldodoron.peakfixes.mixin.biolith;

import com.eldodoron.peakfixes.compat.BiolithFastSearchHelper;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Routes Biolith's vanilla multi-noise biome lookup through vanilla's
 * allocation-free {@code Climate.RTree.search} whenever sub-biome border
 * blending is unused.
 */
@Mixin(targets = "com.terraformersmc.biolith.impl.compat.VanillaCompat", remap = false)
public abstract class BiolithFastVanillaCompatMixin {
    @Redirect(
            method = "getBiome",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Climate$RTree;biolith$searchTreeGet(Lnet/minecraft/world/level/biome/Climate$TargetPoint;Lnet/minecraft/world/level/biome/Climate$DistanceMetric;)Lcom/terraformersmc/biolith/api/biome/BiolithFittestNodes;"
            )
    )
    private static @Coerce Object peakFixes$fastSearchTreeGet(
            @Coerce Object tree,
            Climate.TargetPoint target,
            @Coerce Object metric
    ) {
        return BiolithFastSearchHelper.fastSearchTreeGet(tree, target, metric);
    }
}
