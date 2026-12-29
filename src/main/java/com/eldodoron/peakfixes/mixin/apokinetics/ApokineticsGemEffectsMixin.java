package com.eldodoron.peakfixes.mixin.apokinetics;

import com.eldodoron.peakfixes.compat.ApokineticsFastSocketHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits {@code MachineGemEffects.bonus} and {@code levelValue} when
 * the target block entity has no socketed Apokinetics gems, preventing
 * unnecessary {@code getData()} attachment allocations and compatibility scans.
 */
@Mixin(targets = "com.fishguy129.apokinetics.content.socket.MachineGemEffects", remap = false)
public abstract class ApokineticsGemEffectsMixin {
    @Inject(
            method = "bonus(Lnet/minecraft/world/level/block/entity/BlockEntity;Lcom/fishguy129/apokinetics/content/MachineGem;)D",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$skipUnsocketedBonus(BlockEntity be, @Coerce Object gem, CallbackInfoReturnable<Double> cir) {
        if (!ApokineticsFastSocketHelper.hasAnySockets(be)) {
            cir.setReturnValue(0.0D);
        }
    }

    @Inject(
            method = "levelValue(Lnet/minecraft/world/level/block/entity/BlockEntity;Lcom/fishguy129/apokinetics/content/MachineGem;)D",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void peakFixes$skipUnsocketedLevelValue(BlockEntity be, @Coerce Object gem, CallbackInfoReturnable<Double> cir) {
        if (!ApokineticsFastSocketHelper.hasAnySockets(be)) {
            cir.setReturnValue(0.0D);
        }
    }
}
