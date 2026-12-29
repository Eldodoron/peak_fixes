package com.eldodoron.peakfixes.mixin.apotheosis;

import com.eldodoron.peakfixes.compat.ApothicTrophyDeduplicator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Limits each Twilight Forest boss trophy (floor or wall variant) to at most
 * one counted contribution per enchanting table during stat gathering.
 */
@Mixin(targets = "dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats", remap = false)
public abstract class ApothicEnchantingUniqueTrophyMixin {
    @Shadow
    public static boolean canReadStatsFrom(LevelReader level, BlockPos tablePos, BlockPos offset) {
        throw new AssertionError();
    }

    @Inject(
            method = "gatherStats(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;",
            at = @At("HEAD")
    )
    private static void peakFixes$resetSeenTrophiesOnHead(LevelReader level, BlockPos tablePos, CallbackInfoReturnable<?> cir) {
        ApothicTrophyDeduplicator.reset();
    }

    @Redirect(
            method = "gatherStats(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;canReadStatsFrom(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z"
            )
    )
    private static boolean peakFixes$deduplicateTwilightTrophies(LevelReader level, BlockPos tablePos, BlockPos offset) {
        if (!canReadStatsFrom(level, tablePos, offset)) {
            return false;
        }
        return ApothicTrophyDeduplicator.allowBlock(level, tablePos.offset(offset));
    }

    @Inject(
            method = "gatherStats(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Ldev/shadowsoffire/apothic_enchanting/table/EnchantmentTableStats;",
            at = @At("RETURN")
    )
    private static void peakFixes$resetSeenTrophiesOnReturn(LevelReader level, BlockPos tablePos, CallbackInfoReturnable<?> cir) {
        ApothicTrophyDeduplicator.reset();
    }
}
