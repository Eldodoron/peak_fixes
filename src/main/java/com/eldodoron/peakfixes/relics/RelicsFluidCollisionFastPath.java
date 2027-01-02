package com.eldodoron.peakfixes.relics;

import it.hurts.sskirillss.relics.api.events.common.FluidCollisionEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Allocation-free, non-blocking replacement for Relics' EntityMixin.fluidCollision.
 * Eliminates the per-call int[12][3] and BlockPos allocations and reads fluid states via
 * ChunkSource.getChunkNow so unloaded chunks never block the server thread.
 */
public final class RelicsFluidCollisionFastPath {
    private static final int[] DX = {1, 1, 1, 1, 0, 0, 0, 0, -1, -1, -1, -1};
    private static final int[] DY = {0, 0, -1, 0, 0, 0, -1, 0, 0, 0, -1, 0};
    private static final int[] DZ = {1, 0, 0, -1, 1, 0, 0, -1, 1, 0, 0, -1};

    private RelicsFluidCollisionFastPath() {}

    public static Vec3 fluidCollision(Entity self, Vec3 original) {
        if (!(self instanceof LivingEntity entity) || original.y > 0.0D) {
            return original;
        }

        Level level = entity.getCommandSenderWorld();
        ChunkSource chunkSource = level.getChunkSource();
        BlockPos sourcePos = entity.blockPosition();
        int baseX = sourcePos.getX();
        int baseY = sourcePos.getY();
        int baseZ = sourcePos.getZ();

        double highestValue = original.y;
        FluidState highestFluid = null;
        AABB inflatedBox = null;
        VoxelShape entityShape = null;

        int lastCx = Integer.MIN_VALUE;
        int lastCz = Integer.MIN_VALUE;
        LevelChunk lastChunk = null;

        for (int i = 0; i < DX.length; i++) {
            int px = baseX + DX[i];
            int py = baseY + DY[i];
            int pz = baseZ + DZ[i];

            if (level.isOutsideBuildHeight(py)) {
                continue;
            }

            int cx = px >> 4;
            int cz = pz >> 4;
            if (cx != lastCx || cz != lastCz) {
                lastCx = cx;
                lastCz = cz;
                lastChunk = chunkSource.getChunkNow(cx, cz);
            }
            if (lastChunk == null) {
                continue;
            }

            FluidState fluidState = lastChunk.getFluidState(px, py, pz);
            if (fluidState.isEmpty()) {
                continue;
            }

            if (inflatedBox == null) {
                inflatedBox = entity.getBoundingBox().inflate(0.5D);
            }

            double shapeY = (double) ((float) py + fluidState.getOwnHeight());
            if (inflatedBox.maxX <= px || inflatedBox.minX >= px + 1.0D
                    || inflatedBox.maxY <= shapeY || inflatedBox.minY >= shapeY + 1.0D
                    || inflatedBox.maxZ <= pz || inflatedBox.minZ >= pz + 1.0D) {
                continue;
            }

            if (entityShape == null) {
                entityShape = Shapes.create(inflatedBox);
            }

            VoxelShape shape = Shapes.block().move(px, shapeY, pz);
            if (Shapes.joinIsNotEmpty(shape, entityShape, BooleanOp.AND)) {
                double height = shape.max(Direction.Axis.Y) - entity.getY() - 1.0D;
                if (highestValue < height) {
                    highestValue = height;
                    highestFluid = fluidState;
                }
            }
        }

        if (highestFluid == null) {
            return original;
        }

        FluidCollisionEvent event = new FluidCollisionEvent(entity, highestFluid);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            entity.fallDistance = 0.0F;
            entity.setOnGround(true);
            return new Vec3(original.x, highestValue, original.z);
        }
        return original;
    }
}
