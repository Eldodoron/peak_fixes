package com.eldodoron.peakfixes.mixin.ftbchunks;

import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.Protection;
import dev.ftb.mods.ftbchunks.api.ProtectionPolicy;
import it.hurts.sskirillss.yagm.block.GraveStoneBlock;
import it.hurts.sskirillss.yagm.block.entity.GraveStoneBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Allows players to interact with and break active YAGM graves that they are permitted
 * to access (owner, or anyone after ownerOnlyDurationSeconds expires) inside claimed
 * FTB Chunks territory, while keeping decorative graves and locked graves protected.
 */
@Mixin(targets = "dev.ftb.mods.ftbchunks.data.ClaimedChunkManagerImpl", remap = false)
public abstract class FtbChunksYagmGraveMixin {
    @Redirect(
            method = "shouldPreventInteraction",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbchunks/api/Protection;getProtectionPolicy(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/InteractionHand;Ldev/ftb/mods/ftbchunks/api/ClaimedChunk;Lnet/minecraft/world/entity/Entity;)Ldev/ftb/mods/ftbchunks/api/ProtectionPolicy;"
            ),
            remap = false
    )
    private ProtectionPolicy peakFixes$allowAccessibleYagmGrave(
            Protection protection,
            ServerPlayer player,
            BlockPos pos,
            InteractionHand hand,
            ClaimedChunk chunk,
            Entity targetEntity
    ) {
        ProtectionPolicy policy = protection.getProtectionPolicy(player, pos, hand, chunk, targetEntity);
        if (policy == ProtectionPolicy.ALLOW || chunk == null || player instanceof FakePlayer) {
            return policy;
        }
        if (pos != null
                && (protection == Protection.EDIT_BLOCK
                    || protection == Protection.INTERACT_BLOCK
                    || protection == Protection.EDIT_AND_INTERACT_BLOCK)
                && peakFixes$canAccessActiveYagmGrave(player, pos)) {
            return ProtectionPolicy.ALLOW;
        }
        return policy;
    }

    @Unique
    private static boolean peakFixes$canAccessActiveYagmGrave(ServerPlayer player, BlockPos pos) {
        BlockState state = player.level().getBlockState(pos);
        if (!(state.getBlock() instanceof GraveStoneBlock graveBlock)) {
            return false;
        }
        BlockPos basePos = (graveBlock.isDoubleShape() && state.getValue(GraveStoneBlock.HALF) == DoubleBlockHalf.UPPER)
                ? pos.below()
                : pos;
        BlockEntity be = player.level().getBlockEntity(basePos);
        return be instanceof GraveStoneBlockEntity graveBe
                && !graveBe.isDecorative()
                && graveBe.canBeAccessedBy(player);
    }
}
