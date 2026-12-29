package com.eldodoron.peakfixes.mixin.gnkinetics;

import com.eldodoron.peakfixes.compat.PeakRemappableBlock;
import com.eldodoron.peakfixes.compat.PeakRemappableItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Replaces HashMap/IdentityHashMap lookups in GearsRemapper (invoked on every
 * ItemStack.getItem(), BlockState.getBlock(), and Block.defaultBlockState()
 * call) with direct field reads on {@link Block} and {@link Item}.
 */
@Mixin(targets = "dev.lopyluna.gnkinetics.content.utils.GearsRemapper", remap = false)
public class GearsRemapperMixin {
    @Shadow
    private static Map<Item, Item> ITEM_REMAP;

    @Shadow
    private static Map<Block, Block> BLOCK_REMAP;

    @Unique
    private static final List<Item> peakFixes$remappedItems = new ArrayList<>();
    @Unique
    private static volatile boolean peakFixes$hasItemRemaps = false;

    @Unique
    private static final List<Block> peakFixes$remappedBlocks = new ArrayList<>();
    @Unique
    private static volatile boolean peakFixes$hasBlockRemaps = false;

    @Inject(method = "buildItemRemap", at = @At("TAIL"))
    private static void peakFixes$snapshotItemRemap(CallbackInfo ci) {
        for (Item prev : peakFixes$remappedItems) {
            ((PeakRemappableItem) prev).peakFixes$setRemappedItem(null);
        }
        peakFixes$remappedItems.clear();
        if (ITEM_REMAP == null || ITEM_REMAP.isEmpty()) {
            peakFixes$hasItemRemaps = false;
            return;
        }
        for (Map.Entry<Item, Item> entry : ITEM_REMAP.entrySet()) {
            Item key = entry.getKey();
            Item val = entry.getValue();
            if (key != null && val != null) {
                ((PeakRemappableItem) key).peakFixes$setRemappedItem(val);
                peakFixes$remappedItems.add(key);
            }
        }
        peakFixes$hasItemRemaps = !peakFixes$remappedItems.isEmpty();
    }

    @Inject(method = "buildBlockRemap", at = @At("TAIL"))
    private static void peakFixes$snapshotBlockRemap(CallbackInfo ci) {
        for (Block prev : peakFixes$remappedBlocks) {
            ((PeakRemappableBlock) prev).peakFixes$setRemappedBlock(null);
        }
        peakFixes$remappedBlocks.clear();
        if (BLOCK_REMAP == null || BLOCK_REMAP.isEmpty()) {
            peakFixes$hasBlockRemaps = false;
            return;
        }
        for (Map.Entry<Block, Block> entry : BLOCK_REMAP.entrySet()) {
            Block key = entry.getKey();
            Block val = entry.getValue();
            if (key != null && val != null) {
                ((PeakRemappableBlock) key).peakFixes$setRemappedBlock(val);
                peakFixes$remappedBlocks.add(key);
            }
        }
        peakFixes$hasBlockRemaps = !peakFixes$remappedBlocks.isEmpty();
    }

    /**
     * @author eldodoron
     * @reason Replace map lookup with direct nullable field read on Item.
     */
    @Overwrite
    public static Item remapItem(Item item) {
        if (!peakFixes$hasItemRemaps || item == null) {
            return item;
        }
        Item mapped = ((PeakRemappableItem) item).peakFixes$getRemappedItem();
        return mapped != null ? mapped : item;
    }

    /**
     * @author eldodoron
     * @reason Replace map lookup with direct nullable field read on Block.
     */
    @Overwrite
    public static Block remapBlock(Block block) {
        if (!peakFixes$hasBlockRemaps || block == null) {
            return block;
        }
        Block mapped = ((PeakRemappableBlock) block).peakFixes$getRemappedBlock();
        return mapped != null ? mapped : block;
    }

    @Inject(method = "remapBlockState", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$fastRemapBlockState(BlockState state, CallbackInfoReturnable<BlockState> cir) {
        if (!peakFixes$hasBlockRemaps || state == null) {
            cir.setReturnValue(state);
            return;
        }
        Block mapped = ((PeakRemappableBlock) state.getBlock()).peakFixes$getRemappedBlock();
        if (mapped == null) {
            cir.setReturnValue(state);
        }
    }

    @Inject(method = "remapItemStack", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$fastRemapItemStack(ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        if (!peakFixes$hasItemRemaps || stack == null) {
            cir.setReturnValue(stack);
            return;
        }
        Item mapped = ((PeakRemappableItem) stack.getItem()).peakFixes$getRemappedItem();
        if (mapped == null) {
            cir.setReturnValue(stack);
        }
    }
}
