package com.eldodoron.peakfixes.mixin.simplyswords;

import com.eldodoron.peakfixes.compat.SimplySwordsTracker;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips full-dimension entity iteration inside {@code HivemindSwarmManager.hasActive}
 * when no {@code SimplySwordsBeeEntity} instances exist in the given level.
 */
@Mixin(targets = "net.sweenus.simplyswords.world.HivemindSwarmManager", remap = false)
public abstract class HivemindSwarmManagerMixin {
    @Inject(method = "hasActive", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$fastEmptyCheck(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (!SimplySwordsTracker.hasAnyBees(level)) {
            cir.setReturnValue(false);
        }
    }
}
