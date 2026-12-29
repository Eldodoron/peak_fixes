package com.eldodoron.peakfixes.mixin.cataclysmspellbooks;

import net.acetheeldritchking.cataclysm_spellbooks.spells.holy.PharaohsWrathSpell;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Caps Pharaoh's Wrath duration scaling to 30 seconds (15.0 * 40 ticks = 600 ticks)
 * for both King's Wrath and the spawned sandstorms, and aligns the tooltip value with
 * the actual * 40 tick multiplier.
 */
@Mixin(targets = "net.acetheeldritchking.cataclysm_spellbooks.spells.holy.PharaohsWrathSpell", remap = false)
public abstract class PharaohsWrathSpellMixin {
    @Unique
    private static final float PEAK_MAX_DURATION_POWER = 15.0F;

    @Redirect(
            method = "onCast",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/acetheeldritchking/cataclysm_spellbooks/spells/holy/PharaohsWrathSpell;getSpellPower(ILnet/minecraft/world/entity/Entity;)F"
            ),
            remap = false
    )
    private float peakFixes$capOnCastSpellPower(PharaohsWrathSpell instance, int spellLevel, Entity sourceEntity) {
        return Math.min(instance.getSpellPower(spellLevel, sourceEntity), PEAK_MAX_DURATION_POWER);
    }

    @Redirect(
            method = "getUniqueInfo",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/acetheeldritchking/cataclysm_spellbooks/spells/holy/PharaohsWrathSpell;getSpellPower(ILnet/minecraft/world/entity/Entity;)F"
            ),
            remap = false
    )
    private float peakFixes$capTooltipSpellPower(PharaohsWrathSpell instance, int spellLevel, Entity sourceEntity) {
        return Math.min(instance.getSpellPower(spellLevel, sourceEntity), PEAK_MAX_DURATION_POWER) * 2.0F;
    }
}
