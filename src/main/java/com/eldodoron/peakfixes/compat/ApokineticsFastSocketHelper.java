package com.eldodoron.peakfixes.compat;

import com.fishguy129.apokinetics.content.socket.MachineSocketData;
import com.fishguy129.apokinetics.content.socket.MachineSocketLink;
import com.fishguy129.apokinetics.content.socket.MachineSocketTarget;
import com.fishguy129.apokinetics.registry.AKRegistries;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;

/**
 * Allocation-free fast path checking whether a Create block entity (or its
 * socket owner/connected belt/crushing wheel pair) actually holds any
 * Apokinetics machine gems before running full compatibility checks,
 * stream-sorted BFS resolution, or {@code getData()} attachment creation.
 */
public final class ApokineticsFastSocketHelper {
    private static final Direction[] DIRECTIONS = Direction.values();

    private ApokineticsFastSocketHelper() {}

    public static boolean hasAnySockets(BlockEntity be) {
        if (be == null) {
            return false;
        }
        if (!(be instanceof MachineSocketLink)
                && !(be instanceof BeltBlockEntity)
                && !(be instanceof CrushingWheelBlockEntity)) {
            return hasRawGems(be);
        }
        if (be instanceof CrushingWheelBlockEntity) {
            return hasCrushingWheelSockets(be);
        }
        BlockEntity target = MachineSocketTarget.resolve(be);
        return target != null && hasRawGems(target);
    }

    private static boolean hasRawGems(BlockEntity be) {
        MachineSocketData data = be.getExistingDataOrNull(AKRegistries.MACHINE_SOCKETS);
        return data != null && data.hasAnyGems();
    }

    private static boolean hasCrushingWheelSockets(BlockEntity startBe) {
        if (hasRawGems(startBe)) {
            return true;
        }
        Level level = startBe.getLevel();
        if (level == null || startBe.isRemoved()) {
            return false;
        }
        BlockState startState = startBe.getBlockState();
        if (!startState.hasProperty(BlockStateProperties.AXIS)) {
            return false;
        }
        Direction.Axis axis = startState.getValue(BlockStateProperties.AXIS);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        ArrayList<BlockEntity> queue = null;
        int queueIdx = 0;
        BlockEntity current = startBe;

        while (current != null) {
            BlockPos pos = current.getBlockPos();
            for (Direction dir : DIRECTIONS) {
                if (dir.getAxis() == axis) {
                    continue;
                }
                cursor.setWithOffset(pos, dir);
                BlockEntity adj = level.getBlockEntity(cursor);
                if (!(adj instanceof CrushingWheelControllerBlockEntity)) {
                    continue;
                }
                cursor.setWithOffset(cursor, dir);
                BlockEntity nextBe = level.getBlockEntity(cursor);
                if (!(nextBe instanceof CrushingWheelBlockEntity) || nextBe.isRemoved()) {
                    continue;
                }
                BlockState nextState = nextBe.getBlockState();
                if (!nextState.hasProperty(BlockStateProperties.AXIS)
                        || nextState.getValue(BlockStateProperties.AXIS) != axis) {
                    continue;
                }
                if (nextBe == startBe) {
                    continue;
                }
                if (hasRawGems(nextBe)) {
                    return true;
                }
                if (queue == null) {
                    queue = new ArrayList<>(4);
                    queue.add(startBe);
                }
                if (!queue.contains(nextBe)) {
                    queue.add(nextBe);
                }
            }
            if (queue == null) {
                break;
            }
            queueIdx++;
            if (queueIdx >= queue.size()) {
                break;
            }
            current = queue.get(queueIdx);
        }
        return false;
    }
}
