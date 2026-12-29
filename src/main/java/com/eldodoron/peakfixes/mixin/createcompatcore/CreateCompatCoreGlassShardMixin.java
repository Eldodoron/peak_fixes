package com.eldodoron.peakfixes.mixin.createcompatcore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes Create: Compat Core's glass shard drop handler so it respects canceled break events,
 * Creative mode, and Silk Touch (by passing BLOCK loot context parameters including TOOL),
 * and spawns drops with standard despawn lifetime via {@link Block#popResource}.
 */
@Mixin(targets = "net.mcreator.createcompatcore.procedures.GlassShardDropProcedure", remap = false)
public abstract class CreateCompatCoreGlassShardMixin {
    @Unique
    private static final ResourceKey<LootTable> PEAK_GLASS_DROP_TABLE = ResourceKey.create(
            Registries.LOOT_TABLE,
            ResourceLocation.withDefaultNamespace("blocks/glass_drop")
    );

    @Inject(method = "onBlockBreak", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$safeGlassShardDrop(BlockEvent.BreakEvent event, CallbackInfo ci) {
        ci.cancel();

        if (event.isCanceled()) {
            return;
        }

        BlockState state = event.getState();
        if (state.getBlock() != Blocks.GLASS) {
            return;
        }

        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        Player player = event.getPlayer();
        if (player != null && player.isCreative()) {
            return;
        }

        BlockPos pos = event.getPos();
        ItemStack tool = player != null ? player.getMainHandItem() : ItemStack.EMPTY;

        LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(PEAK_GLASS_DROP_TABLE);
        LootParams.Builder paramsBuilder = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool);
        if (player != null) {
            paramsBuilder.withOptionalParameter(LootContextParams.THIS_ENTITY, player);
        }

        LootParams params = paramsBuilder.create(LootContextParamSets.BLOCK);
        for (ItemStack stack : table.getRandomItems(params)) {
            Block.popResource(serverLevel, pos, stack);
        }
    }
}
