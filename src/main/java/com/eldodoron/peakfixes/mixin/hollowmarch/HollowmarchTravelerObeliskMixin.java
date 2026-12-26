package com.eldodoron.peakfixes.mixin.hollowmarch;

import com.eldodoron.peakfixes.compat.HollowmarchObeliskHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Replaces Hollowmarch's chunk-loading {@code TravelerObeliskLogic.isPlayerInRadius} scan
 * with a non-loading, build-height-guarded, chunk-section palette-pruned check.
 */
@Mixin(targets = "com.overyourhead.hollowmarch.common.block.obelisk.TravelerObeliskBlock$TravelerObeliskLogic", remap = false)
public abstract class HollowmarchTravelerObeliskMixin {
    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$failed = false;

    @Unique
    private static Class<?> peakFixes$obeliskClass;

    @Unique
    private static Predicate<BlockState> peakFixes$obeliskPredicate;

    @Inject(method = "isPlayerInRadius", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$nonLoadingPaletteScan(Level level, Player player, int radius, CallbackInfoReturnable<Boolean> cir) {
        if (peakFixes$failed) {
            return;
        }
        if (!peakFixes$resolved && !peakFixes$resolve()) {
            return;
        }
        cir.setReturnValue(HollowmarchObeliskHelper.isBlockClassInRadius(
                level, player, radius, peakFixes$obeliskClass, peakFixes$obeliskPredicate));
    }

    @Unique
    private static synchronized boolean peakFixes$resolve() {
        if (peakFixes$resolved) {
            return true;
        }
        if (peakFixes$failed) {
            return false;
        }
        try {
            Class<?> obeliskClass = Class.forName("com.overyourhead.hollowmarch.common.block.obelisk.TravelerObeliskBlock");
            peakFixes$obeliskClass = obeliskClass;
            peakFixes$obeliskPredicate = state -> obeliskClass.isInstance(state.getBlock());
            peakFixes$resolved = true;
            return true;
        } catch (Throwable t) {
            peakFixes$failed = true;
            return false;
        }
    }
}
