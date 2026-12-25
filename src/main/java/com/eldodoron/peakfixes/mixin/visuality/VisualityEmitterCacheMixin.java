package com.eldodoron.peakfixes.mixin.visuality;

import com.eldodoron.peakfixes.compat.VisualityCache;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IdentityHashMap;

/**
 * Caches resolved ambient particle emitters per {@code Block} instance to avoid linear tag
 * scans inside {@code Block.animateTick}.
 */
@Mixin(targets = "plus.dragons.visuality.config.BlockAmbientParticleConfig", remap = false)
public abstract class VisualityEmitterCacheMixin {
    @Unique
    private static final Object peakFixes$NO_EMITTER = new Object();

    @Unique
    private final IdentityHashMap<Block, Object> peakFixes$emitterCache = new IdentityHashMap<>(256);

    @Unique
    private int peakFixes$seenEpoch = -1;

    @Inject(method = "resetRuntimeData", at = @At("HEAD"), remap = false)
    private void peakFixes$clearOnReset(CallbackInfo ci) {
        this.peakFixes$emitterCache.clear();
    }

    @Inject(method = "apply", at = @At("RETURN"), remap = false)
    private void peakFixes$clearOnApply(CallbackInfoReturnable<Object> cir) {
        this.peakFixes$emitterCache.clear();
    }

    @Inject(method = "findEmitter", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$lookupCachedEmitter(BlockState state, CallbackInfoReturnable<Object> cir) {
        int epoch = VisualityCache.getEpoch();
        if (this.peakFixes$seenEpoch != epoch) {
            this.peakFixes$emitterCache.clear();
            this.peakFixes$seenEpoch = epoch;
        }
        Object cached = this.peakFixes$emitterCache.get(state.getBlock());
        if (cached != null) {
            cir.setReturnValue(cached == peakFixes$NO_EMITTER ? null : cached);
        }
    }

    @Inject(method = "findEmitter", at = @At("RETURN"), remap = false)
    private void peakFixes$storeCachedEmitter(BlockState state, CallbackInfoReturnable<Object> cir) {
        Object result = cir.getReturnValue();
        this.peakFixes$emitterCache.put(state.getBlock(), result != null ? result : peakFixes$NO_EMITTER);
    }
}
