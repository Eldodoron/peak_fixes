package com.eldodoron.peakfixes.mixin.sable;

import com.eldodoron.peakfixes.sable.SableFastPath;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Skips Sable's {@code getContaining}, {@code BoundingBox3d}, {@code Matrix4d}, and
 * {@code getAllIntersecting} allocations inside {@code SubLevelInclusiveLevelEntityGetter}
 * when the queried level has zero active sublevels.
 */
@Mixin(targets = "dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter", remap = false)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class SableEmptyEntityGetterMixin {
    @Shadow(remap = false)
    @Final
    private Level level;

    @Shadow(remap = false)
    @Final
    private LevelEntityGetter delegate;

    @Inject(
            method = "get(Lnet/minecraft/world/phys/AABB;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$fastGetConsumer(AABB aabb, Consumer consumer, CallbackInfo ci) {
        if (aabb.getSize() <= 100000.0D && SableFastPath.hasNoSubLevels(this.level)) {
            this.delegate.get(aabb, consumer);
            ci.cancel();
        }
    }

    @Inject(
            method = "get(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$fastGetTyped(EntityTypeTest test, AABB aabb, AbortableIterationConsumer consumer, CallbackInfo ci) {
        if (aabb.getSize() <= 100000.0D && SableFastPath.hasNoSubLevels(this.level)) {
            this.delegate.get(test, aabb, consumer);
            ci.cancel();
        }
    }
}
