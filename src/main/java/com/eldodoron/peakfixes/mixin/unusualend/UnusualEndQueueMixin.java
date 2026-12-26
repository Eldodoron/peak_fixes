package com.eldodoron.peakfixes.mixin.unusualend;

import com.eldodoron.peakfixes.compat.UnusualEndClientWorkQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects client-thread calls to {@code UnusualEnd.queueServerWork} onto the client tick
 * queue so client-level lambdas (such as {@code ClientLevel.playLocalSound}) never execute
 * on the integrated server thread or leak unloaded client levels in the static server queue.
 */
@Mixin(targets = "net.sweety.unusualend.UnusualEnd", remap = false)
public abstract class UnusualEndQueueMixin {
    @Inject(method = "queueServerWork", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$routeClientWork(int tick, Runnable action, CallbackInfo ci) {
        if (UnusualEndClientWorkQueue.isClientRenderThread()) {
            UnusualEndClientWorkQueue.enqueue(tick, action);
            ci.cancel();
        }
    }
}
