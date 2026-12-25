package com.eldodoron.peakfixes.mixin.hollowmarch;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Checks that a living entity wears an enchanted helmet before Hollowmarch's
 * {@code BlessingOfTheTidesHandler} executes {@code isInWaterRainOrBubble()}
 * heightmap and biome rain lookups.
 */
@Mixin(targets = "com.overyourhead.hollowmarch.common.enchantment.BlessingOfTheTidesHandler", remap = false)
public abstract class HollowmarchBlessingMixin {
    @Inject(method = "onEntityTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$requireEnchantedHelmet(EntityTickEvent.Post event, CallbackInfo ci) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide) {
            ci.cancel();
            return;
        }
        ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
        if (head.isEmpty() || !head.isEnchanted()) {
            ci.cancel();
        }
    }
}
