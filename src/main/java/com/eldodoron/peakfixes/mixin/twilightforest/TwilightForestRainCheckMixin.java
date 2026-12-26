package com.eldodoron.peakfixes.mixin.twilightforest;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import twilightforest.asmhooks.BlockHooks;
import twilightforest.block.CloudBlock;
import twilightforest.config.TFConfig;

/**
 * Adds a WORLD_SURFACE heightmap fast-exit and reuses a single MutableBlockPos
 * inside Twilight Forest's {@link BlockHooks#isRainingAt} scan loop.
 */
@Mixin(value = BlockHooks.class, remap = false)
public abstract class TwilightForestRainCheckMixin {
    @Inject(method = "isRainingAt", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$fastIsRainingAt(boolean isRaining, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (isRaining) {
            cir.setReturnValue(true);
            return;
        }
        int dist = TFConfig.commonCloudBlockPrecipitationDistance;
        if (dist <= 0 || !level.hasChunkAt(pos)) {
            cir.setReturnValue(false);
            return;
        }
        LevelChunk chunk = level.getChunkAt(pos);
        int startY = pos.getY();
        int surfaceTopY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX() & 15, pos.getZ() & 15);
        if (surfaceTopY < startY) {
            cir.setReturnValue(false);
            return;
        }
        int endY = Math.min(startY + dist, surfaceTopY + 1);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(pos.getX(), startY, pos.getZ());
        for (int y = startY; y < endY; y++) {
            cursor.setY(y);
            BlockState state = chunk.getBlockState(cursor);
            if (state.getBlock() instanceof CloudBlock cloud) {
                if (cloud.getCurrentPrecipitation(cursor.immutable(), level, level.getRainLevel(1.0F)).getLeft() == Biome.Precipitation.RAIN) {
                    cir.setReturnValue(true);
                    return;
                }
            }
            if (Heightmap.Types.MOTION_BLOCKING.isOpaque().test(state)) {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
