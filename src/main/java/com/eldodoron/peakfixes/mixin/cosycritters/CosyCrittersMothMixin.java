package com.eldodoron.peakfixes.mixin.cosycritters;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evaluates time-of-day and block light level before Cosy Critters performs a noise biome
 * lookup in {@code trySpawnMoth}.
 */
@Mixin(targets = "pigcart.cosycritters.CosyCritters", remap = false)
public abstract class CosyCrittersMothMixin {
    @Inject(method = "trySpawnMoth", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$checkTimeAndLightFirst(ClientLevel level, BlockPos pos, CallbackInfo ci) {
        if (level == null || (level.dayTime() % 24000L) < 13000L || level.getBrightness(LightLayer.BLOCK, pos) <= 13) {
            ci.cancel();
        }
    }
}
