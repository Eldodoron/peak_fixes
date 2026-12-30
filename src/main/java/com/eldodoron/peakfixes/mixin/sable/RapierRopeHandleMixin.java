package com.eldodoron.peakfixes.mixin.sable;

import com.eldodoron.peakfixes.sable.PeakFixesSableRope;
import com.eldodoron.peakfixes.sable.SableBodyTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.rope.RapierRopeHandle", remap = false)
public abstract class RapierRopeHandleMixin implements PeakFixesSableRope {
    @Shadow(remap = false)
    @Final
    private long sceneHandle;

    @Shadow(remap = false)
    @Final
    private long handle;

    @Override
    public long peakFixes$sceneHandle() {
        return this.sceneHandle;
    }

    @Override
    public long peakFixes$handle() {
        return this.handle;
    }

    @Inject(method = "create", at = @At("RETURN"), remap = false)
    private static void peakFixes$onRopeCreate(CallbackInfoReturnable<Object> cir) {
        if (cir.getReturnValue() instanceof PeakFixesSableRope rope) {
            SableBodyTracker.addRope(rope.peakFixes$sceneHandle(), rope.peakFixes$handle());
        }
    }

    @Inject(method = "remove", at = @At("RETURN"), remap = false)
    private void peakFixes$onRopeRemove(CallbackInfo ci) {
        SableBodyTracker.removeRope(this.sceneHandle, this.handle);
    }
}
