package com.eldodoron.peakfixes.mixin.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Samples biome preview maps directly from the dimension's {@code BiomeSource}
 * instead of calling {@link ServerLevel#getBiome(BlockPos)}, avoiding synchronous
 * chunk loads and generation across up to 1,024 distant chunks on the server thread
 * whenever cartographers or loot tables create explorer maps.
 */
@Mixin(MapItem.class)
public abstract class MapItemBiomePreviewMixin {
    @Redirect(
            method = "renderBiomePreviewMap",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"
            )
    )
    private static Holder<Biome> peakFixes$sampleNoiseBiomeWithoutChunkLoad(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(
                QuartPos.fromBlock(pos.getX()),
                QuartPos.fromBlock(pos.getY()),
                QuartPos.fromBlock(pos.getZ()),
                level.getChunkSource().randomState().sampler()
        );
    }
}
