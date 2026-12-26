package com.eldodoron.peakfixes.mixin.gnkinetics;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Replaces HashMap lookups in GearsRemapper (invoked on every ItemStack.getItem()
 * and BlockState.getBlock() call) with an allocation-free empty-check fast path
 * and IdentityHashMap lookup.
 */
@Mixin(targets = "dev.lopyluna.gnkinetics.content.utils.GearsRemapper", remap = false)
public class GearsRemapperMixin {
    @Shadow
    private static Map<Item, Item> ITEM_REMAP;

    @Shadow
    private static Map<Block, Block> BLOCK_REMAP;

    @Unique
    private static volatile IdentityHashMap<Item, Item> peakFixes$fastItemRemap = new IdentityHashMap<>();
    @Unique
    private static volatile boolean peakFixes$hasItemRemaps = false;

    @Unique
    private static volatile IdentityHashMap<Block, Block> peakFixes$fastBlockRemap = new IdentityHashMap<>();
    @Unique
    private static volatile boolean peakFixes$hasBlockRemaps = false;

    @Inject(method = "buildItemRemap", at = @At("TAIL"))
    private static void peakFixes$snapshotItemRemap(CallbackInfo ci) {
        if (ITEM_REMAP == null || ITEM_REMAP.isEmpty()) {
            peakFixes$fastItemRemap = new IdentityHashMap<>();
            peakFixes$hasItemRemaps = false;
            return;
        }
        peakFixes$fastItemRemap = new IdentityHashMap<>(ITEM_REMAP);
        peakFixes$hasItemRemaps = true;
    }

    @Inject(method = "buildBlockRemap", at = @At("TAIL"))
    private static void peakFixes$snapshotBlockRemap(CallbackInfo ci) {
        if (BLOCK_REMAP == null || BLOCK_REMAP.isEmpty()) {
            peakFixes$fastBlockRemap = new IdentityHashMap<>();
            peakFixes$hasBlockRemaps = false;
            return;
        }
        peakFixes$fastBlockRemap = new IdentityHashMap<>(BLOCK_REMAP);
        peakFixes$hasBlockRemaps = true;
    }

    /**
     * @author eldodoron
     * @reason Avoid HashMap lookup and CallbackInfoReturnable allocation on ItemStack.getItem()
     */
    @Overwrite
    public static Item remapItem(Item item) {
        if (!peakFixes$hasItemRemaps) {
            return item;
        }
        Item mapped = peakFixes$fastItemRemap.get(item);
        return mapped != null ? mapped : item;
    }

    /**
     * @author eldodoron
     * @reason Avoid HashMap lookup and CallbackInfoReturnable allocation on BlockState.getBlock()
     */
    @Overwrite
    public static Block remapBlock(Block block) {
        if (!peakFixes$hasBlockRemaps) {
            return block;
        }
        Block mapped = peakFixes$fastBlockRemap.get(block);
        return mapped != null ? mapped : block;
    }
}
