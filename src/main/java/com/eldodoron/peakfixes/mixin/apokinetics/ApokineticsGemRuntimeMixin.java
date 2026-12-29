package com.eldodoron.peakfixes.mixin.apokinetics;

import com.eldodoron.peakfixes.compat.ApokineticsFastSocketHelper;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits {@code MachineGemRuntime.adjustKineticSpeed} when the target
 * kinetic block entity has no socketed Apokinetics gems, avoiding four
 * redundant target-resolution and attachment lookups per {@code getSpeed()} call.
 */
@Mixin(targets = "com.fishguy129.apokinetics.content.socket.MachineGemRuntime", remap = false)
public abstract class ApokineticsGemRuntimeMixin {
    @Inject(method = "adjustKineticSpeed", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$skipUnsocketedKineticSpeed(KineticBlockEntity be, float speed, CallbackInfoReturnable<Float> cir) {
        if (speed == 0.0f || be == null || !ApokineticsFastSocketHelper.hasAnySockets(be)) {
            cir.setReturnValue(speed);
        }
    }
}
