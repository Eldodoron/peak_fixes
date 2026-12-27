package com.eldodoron.peakfixes.mixin.alexscaves;

import com.eldodoron.peakfixes.compat.AlexsCavesMovingBlockTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Skips Alex's Caves' per-move {@code getEntitiesOfClass(AbstractMovingBlockEntity)} scan
 * in levels that currently have zero moving block entities loaded.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil", remap = false)
public abstract class AlexsCavesMovingBlockCollisionMixin {
    @Inject(
            method = "getMovingBlockCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$skipEmptyMovingBlocks(
            Entity entity,
            AABB aabb,
            CallbackInfoReturnable<List<VoxelShape>> cir
    ) {
        if (entity != null && !AlexsCavesMovingBlockTracker.hasMovingBlocks(entity.level())) {
            cir.setReturnValue(List.of());
        }
    }
}
