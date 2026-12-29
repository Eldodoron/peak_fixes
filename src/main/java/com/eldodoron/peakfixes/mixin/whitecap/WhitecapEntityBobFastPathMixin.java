package com.eldodoron.peakfixes.mixin.whitecap;

import dev.fallingcloud.whitecap.Whitecap;
import dev.fallingcloud.whitecap.physics.EntityBob;
import dev.fallingcloud.whitecap.render.WhitecapRenderer;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Short-circuits Whitecap {@code EntityBob.offsetOf} when no bobbing ramps are active and
 * Whitecap is either standing down or has zero loaded ocean tiles, avoiding per-item frame work
 * around inland water streams and bubble columns.
 */
@Mixin(value = EntityBob.class, remap = false)
public abstract class WhitecapEntityBobFastPathMixin {
    @Shadow
    private Int2ObjectOpenHashMap<?> ramps;

    @Inject(method = "offsetOf(Lnet/minecraft/world/entity/Entity;F)D", at = @At("HEAD"), cancellable = true)
    private void peakFixes$skipWhenNoOceanTiles(Entity entity, float partialTick, CallbackInfoReturnable<Double> cir) {
        if (this.ramps.isEmpty() && (Whitecap.standingDown() || WhitecapRenderer.INSTANCE.store().tiles().isEmpty())) {
            cir.setReturnValue(0.0D);
        }
    }
}
