package com.eldodoron.peakfixes.mixin.meridian;

import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Avoids calling getCarvingMask() on ImposterProtoChunk wrappers during
 * Meridian's fixed-feature chunk capture (ImposterProtoChunk extends
 * ProtoChunk but throws UnsupportedOperationException).
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.aic", remap = false)
public abstract class MeridianImposterCarvingMaskMixin {
    @Redirect(
            method = "a(Lnet/minecraft/world/level/chunk/ChunkAccess;)Lcom/leclowndu93150/meridian/obf/aic;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ProtoChunk;getCarvingMask(Lnet/minecraft/world/level/levelgen/GenerationStep$Carving;)Lnet/minecraft/world/level/chunk/CarvingMask;"
            )
    )
    private static CarvingMask peakFixes$safeGetCarvingMask(ProtoChunk chunk, GenerationStep.Carving step) {
        if (chunk instanceof ImposterProtoChunk) {
            return null;
        }
        return chunk.getCarvingMask(step);
    }
}
