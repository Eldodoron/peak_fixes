package com.eldodoron.peakfixes.mixin.caelus;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Skips Caelus's per-tick {@code FALL_FLYING} attribute lookup and {@code canElytraFly}
 * check on non-player mobs with an empty chest slot, allowing one cleanup tick after
 * a chest item is removed.
 */
@Mixin(targets = "com.illusivesoulworks.caelus.common.CaelusEvents", remap = false)
public abstract class CaelusEventsMixin {
    @Unique
    private static final Set<LivingEntity> PEAK_FIXES_CHEST_MOBS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    @Inject(method = "livingTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$skipEmptyChestNonPlayers(LivingEntity living, CallbackInfo ci) {
        if (living instanceof Player) {
            return;
        }
        if (!living.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            PEAK_FIXES_CHEST_MOBS.add(living);
            return;
        }
        if (PEAK_FIXES_CHEST_MOBS.remove(living)) {
            return;
        }
        ci.cancel();
    }
}
