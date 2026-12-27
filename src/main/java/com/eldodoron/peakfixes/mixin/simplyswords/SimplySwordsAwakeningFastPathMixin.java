package com.eldodoron.peakfixes.mixin.simplyswords;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Returns {@code false} immediately when {@code AwakeningApi.isAbilityUnlocked}
 * is queried with an empty {@link ItemStack} (called repeatedly inside {@code MobEntityMixin}).
 */
@Mixin(targets = "net.sweenus.simplyswords.api.AwakeningApi", remap = false)
public abstract class SimplySwordsAwakeningFastPathMixin {
    @Inject(
            method = "isAbilityUnlocked(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$skipEmptyStack(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack == null || stack.isEmpty()) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}
