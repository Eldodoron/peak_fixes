package com.eldodoron.peakfixes.mixin.ironsspellbooks;

import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reuses Iron's Spellbooks' shared {@code emptySyncedData} singleton for non-magic,
 * non-player living entities instead of allocating a fresh {@link SyncedSpellData}
 * on every render frame.
 */
@Mixin(targets = "io.redspace.ironsspellbooks.player.ClientMagicData", remap = false)
public abstract class IronsSpellbooksClientMagicDataMixin {
    @Shadow(remap = false)
    @Final
    private static SyncedSpellData emptySyncedData;

    @Inject(method = "getSyncedSpellData", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$reuseEmptySyncedData(
            LivingEntity livingEntity,
            CallbackInfoReturnable<SyncedSpellData> cir
    ) {
        if (!(livingEntity instanceof Player) && !(livingEntity instanceof IMagicEntity)) {
            cir.setReturnValue(emptySyncedData);
        }
    }
}
