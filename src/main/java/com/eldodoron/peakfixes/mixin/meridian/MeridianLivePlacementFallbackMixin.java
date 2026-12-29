package com.eldodoron.peakfixes.mixin.meridian;

import com.eldodoron.peakfixes.compat.MeridianStructurifyCompat;
import com.leclowndu93150.meridian.obf.ass;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prevents Meridian from falling back to unpatched static placement when a
 * structure set is excluded from ChunkGeneratorStructureState, and guards
 * live StructurePlacement.isStructureChunk calls for worker-thread safety.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.abi", remap = false)
public abstract class MeridianLivePlacementFallbackMixin {
    @Unique
    private static final Logger PEAK_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static final Set<String> PEAK_LOGGED_ERRORS = ConcurrentHashMap.newKeySet();

    @Unique
    private static final ass PEAK_NEVER_STARTS = (chunkX, chunkZ) -> false;

    @Shadow
    private ChunkGeneratorStructureState a;

    @Redirect(
            method = "a(Ljava/lang/String;)Ljava/util/Optional;",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Optional;empty()Ljava/util/Optional;",
                    ordinal = 0
            )
    )
    private Optional<?> peakFixes$suppressExcludedStructureSet() {
        if (this.a != null) {
            return Optional.of(PEAK_NEVER_STARTS);
        }
        return Optional.empty();
    }

    @Redirect(
            method = "a(Ljava/lang/String;)Ljava/util/Optional;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/structure/placement/StructurePlacement;isStructureChunk(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;II)Z"
            )
    )
    private boolean peakFixes$safeProbeIsStructureChunk(StructurePlacement placement, ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        boolean prev = MeridianStructurifyCompat.pushOriginalPlacementChunksOnly();
        try {
            return placement.isStructureChunk(state, chunkX, chunkZ);
        } finally {
            MeridianStructurifyCompat.popOriginalPlacementChunksOnly(prev);
        }
    }

    @Redirect(
            method = "a(Lnet/minecraft/world/level/levelgen/structure/placement/StructurePlacement;II)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/structure/placement/StructurePlacement;isStructureChunk(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;II)Z"
            )
    )
    private boolean peakFixes$safeIsStructureChunk(StructurePlacement placement, ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        try {
            boolean prev = MeridianStructurifyCompat.pushOriginalPlacementChunksOnly();
            try {
                return placement.isStructureChunk(state, chunkX, chunkZ);
            } finally {
                MeridianStructurifyCompat.popOriginalPlacementChunksOnly(prev);
            }
        } catch (RuntimeException | LinkageError e) {
            String key = placement.getClass().getName();
            if (PEAK_LOGGED_ERRORS.add(key)) {
                PEAK_LOGGER.warn("[PEAK Fixes] Live Meridian structure placement check failed for {}: {}", key, e.toString());
            }
            return false;
        }
    }
}
