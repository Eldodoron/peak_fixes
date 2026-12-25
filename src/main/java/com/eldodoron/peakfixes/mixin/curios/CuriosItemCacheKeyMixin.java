package com.eldodoron.peakfixes.mixin.curios;

import com.eldodoron.peakfixes.compat.CuriosKeyCache;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Caches default {@link ItemStack} creation and {@code Curios.itemCacheKey} computation per
 * {@link Item} inside {@code CurioInventoryCapability.findCurios(Item)} and
 * {@code findFirstCurio(Item)}.
 */
@Mixin(targets = "top.theillusivec4.curios.common.capability.CurioInventoryCapability", remap = false)
public abstract class CuriosItemCacheKeyMixin {
    @Redirect(
            method = {
                    "findCurios(Lnet/minecraft/world/item/Item;)Ljava/util/List;",
                    "findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/Item;getDefaultInstance()Lnet/minecraft/world/item/ItemStack;"
            ),
            remap = false
    )
    private ItemStack peakFixes$cachedDefaultInstance(Item item) {
        return CuriosKeyCache.getCachedDefaultInstance(item);
    }

    @Redirect(
            method = {
                    "findCurios(Lnet/minecraft/world/item/Item;)Ljava/util/List;",
                    "findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Ltop/theillusivec4/curios/Curios;itemCacheKey(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;"
            ),
            remap = false
    )
    private String peakFixes$cachedItemCacheKey(ItemStack stack) {
        return CuriosKeyCache.getCachedItemKey(stack);
    }
}
