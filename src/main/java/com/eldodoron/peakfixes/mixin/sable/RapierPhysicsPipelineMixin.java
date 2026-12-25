package com.eldodoron.peakfixes.mixin.sable;

import com.eldodoron.peakfixes.sable.PeakFixesSablePipeline;
import com.eldodoron.peakfixes.sable.SableBodyTracker;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
public abstract class RapierPhysicsPipelineMixin implements PeakFixesSablePipeline {
    @Shadow(remap = false)
    @Final
    private Int2ObjectMap<?> activeSubLevels;

    @Shadow(remap = false)
    @Final
    private Object2ObjectMap<?, ?> activeContraptions;

    @Shadow(remap = false)
    @Final
    private Long2LongOpenHashMap recentCollisions;

    @Shadow(remap = false)
    @Final
    private ReferenceList<?> queuedWakeUps;

    @Shadow(remap = false)
    protected abstract long getSceneHandle();

    @Inject(method = "dispose", at = @At("HEAD"), remap = false)
    private void peakFixes$onDispose(CallbackInfo ci) {
        try {
            SableBodyTracker.disposeScene(this.getSceneHandle());
        } catch (IllegalStateException ignored) {
            // Scene was never initialized or already disposed.
        }
    }

    @Override
    public boolean peakFixes$isIdle() {
        if (!this.activeSubLevels.isEmpty()
                || !this.activeContraptions.isEmpty()
                || !this.recentCollisions.isEmpty()
                || !this.queuedWakeUps.isEmpty()) {
            return false;
        }
        try {
            return !SableBodyTracker.hasExtraBodies(this.getSceneHandle());
        } catch (IllegalStateException ignored) {
            return true;
        }
    }
}
