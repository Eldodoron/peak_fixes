package com.eldodoron.peakfixes.mixin.multiplayerbosses;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Accepts both per-entry 3-string tint lists and the outer list of 3-element
 * tint entries so NeoForge's FileWatcher does not repeatedly reject and rewrite
 * multiplayerbosses-client.toml during startup.
 */
@Mixin(targets = "co.basin.multiplayerbosses.client.ClientConfig", remap = false)
public class MultiplayerBossesConfigMixin {
    @Inject(method = "validateLootbagTints", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$acceptOuterOrInnerList(Object obj, CallbackInfoReturnable<Boolean> cir) {
        if (!(obj instanceof List<?> list)) {
            cir.setReturnValue(false);
            return;
        }
        if (list.isEmpty()) {
            cir.setReturnValue(true);
            return;
        }
        if (list.get(0) instanceof List<?>) {
            for (Object entry : list) {
                if (!(entry instanceof List<?> inner) || inner.size() != 3) {
                    cir.setReturnValue(false);
                    return;
                }
            }
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(list.size() == 3);
    }
}
