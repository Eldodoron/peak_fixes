package com.eldodoron.peakfixes.mixin.alexscaves;

import com.eldodoron.peakfixes.compat.AlexsCavesStructureCheck;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.Set;

/**
 * Skips Alex's Caves' 3D BiomeSource.getBiomesWithin scan inside vanilla
 * structure findGenerationPoint hooks when ACBiomeRarity reports no Alex's
 * Caves biome anywhere within the requested radius.
 */
@Mixin(BiomeSource.class)
public abstract class AlexsCavesFastGetBiomesWithinMixin {
    @Inject(method = "getBiomesWithin", at = @At("HEAD"), cancellable = true)
    private void peakFixes$fastAcGetBiomesWithin(
            int x,
            int y,
            int z,
            int radius,
            Climate.Sampler sampler,
            CallbackInfoReturnable<Set<Holder<Biome>>> cir
    ) {
        AlexsCavesStructureCheck.Context ctx = AlexsCavesStructureCheck.consumeIfMatching(this, radius);
        if (ctx != null && !AlexsCavesStructureCheck.hasNearbyAlexsCavesBiome(ctx.seed, x, z, radius, ctx.abyssalOnly)) {
            cir.setReturnValue(Collections.emptySet());
        }
    }
}
