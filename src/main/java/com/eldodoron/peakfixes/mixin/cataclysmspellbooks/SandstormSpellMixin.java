package com.eldodoron.peakfixes.mixin.cataclysmspellbooks;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Caps Sandstorm spell entity lifespan to 30 seconds (600 ticks).
 */
@Mixin(targets = "net.acetheeldritchking.cataclysm_spellbooks.spells.nature.SandstormSpell", remap = false)
public abstract class SandstormSpellMixin {
    @Unique
    private static final float PEAK_MAX_LIFESPAN_TICKS = 600.0F;

    @Inject(method = "getLifespan", at = @At("RETURN"), cancellable = true, remap = false)
    private void peakFixes$capLifespan(int spellLevel, LivingEntity caster, CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() > PEAK_MAX_LIFESPAN_TICKS) {
            cir.setReturnValue(PEAK_MAX_LIFESPAN_TICKS);
        }
    }
}
