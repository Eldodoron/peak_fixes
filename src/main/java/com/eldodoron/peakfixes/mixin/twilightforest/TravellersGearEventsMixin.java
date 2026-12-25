package com.eldodoron.peakfixes.mixin.twilightforest;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Skips Twilight Forest's per-tick Traveller's Gear modifier checks and data-attachment
 * lookups on unarmored non-player mobs, while allowing one cleanup tick whenever armor
 * is removed from a previously armored mob.
 */
@Mixin(targets = "twilightforest.events.TravellersGearEvents", remap = false)
public abstract class TravellersGearEventsMixin {
    @Unique
    private static final Set<LivingEntity> PEAK_FIXES_ARMORED_MOBS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    @Inject(method = "updateOtherModifiers", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$skipUnarmoredNonPlayers(EntityTickEvent.Post event, CallbackInfo ci) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            ci.cancel();
            return;
        }
        if (living instanceof Player) {
            return;
        }
        boolean hasArmor = !living.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                || !living.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !living.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                || !living.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        if (hasArmor) {
            PEAK_FIXES_ARMORED_MOBS.add(living);
            return;
        }
        if (PEAK_FIXES_ARMORED_MOBS.remove(living)) {
            return;
        }
        ci.cancel();
    }
}
