package com.eldodoron.peakfixes.mixin.sable;

import com.eldodoron.peakfixes.sable.PeakFixesSableBox;
import com.eldodoron.peakfixes.sable.SableBodyTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.box.RapierBoxHandle", remap = false)
public abstract class RapierBoxHandleMixin implements PeakFixesSableBox {
    @Shadow(remap = false)
    @Final
    private long sceneHandle;

    @Shadow(remap = false)
    @Final
    private int id;

    @Override
    public long peakFixes$sceneHandle() {
        return this.sceneHandle;
    }

    @Override
    public int peakFixes$id() {
        return this.id;
    }

    @Inject(method = "create", at = @At("RETURN"), remap = false)
    private static void peakFixes$onBoxCreate(CallbackInfoReturnable<Object> cir) {
        if (cir.getReturnValue() instanceof PeakFixesSableBox box) {
            SableBodyTracker.addBox(box.peakFixes$sceneHandle(), box.peakFixes$id());
        }
    }

    @Inject(method = "remove", at = @At("RETURN"), remap = false)
    private void peakFixes$onBoxRemove(CallbackInfo ci) {
        SableBodyTracker.removeBox(this.sceneHandle, this.id);
    }
}
