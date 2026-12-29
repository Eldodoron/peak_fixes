package com.eldodoron.peakfixes.mixin.gnkinetics;

import com.eldodoron.peakfixes.compat.PeakRemappableItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a direct nullable remap target field to {@link Item} for O(1)
 * remapping inside GnKinetics' {@code GearsRemapper}.
 */
@Mixin(Item.class)
public abstract class GearsRemapperItemFieldMixin implements PeakRemappableItem {
    @Unique
    private Item peakFixes$remappedItem;

    @Override
    public Item peakFixes$getRemappedItem() {
        return this.peakFixes$remappedItem;
    }

    @Override
    public void peakFixes$setRemappedItem(Item mapped) {
        this.peakFixes$remappedItem = mapped;
    }
}
