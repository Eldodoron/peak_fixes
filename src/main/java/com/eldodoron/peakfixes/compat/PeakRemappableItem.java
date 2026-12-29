package com.eldodoron.peakfixes.compat;

import net.minecraft.world.item.Item;

/**
 * Direct field accessor mixed into {@link Item} to avoid IdentityHashMap
 * lookups on every ItemStack.getItem() call inside GnKinetics' GearsRemapper.
 */
public interface PeakRemappableItem {
    Item peakFixes$getRemappedItem();

    void peakFixes$setRemappedItem(Item mapped);
}
