package com.eldodoron.peakfixes.mixin.additionalattributes;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Defers freezing {@code BuiltInRegistries.ATTRIBUTE} during Iron's Spellbooks
 * {@code RegisterEvent} passes. NeoForge already unfreezes registries before
 * {@code postRegisterEvents()} and freezes them once in {@code GameData.freezeData()}
 * after {@code CommonHooks.modifyAttributes()} populates {@code FORGE_ATTRIBUTES}.
 * Prematurely freezing twice triggers {@code DefaultAttributes.validate()} twice
 * while modded entity attributes are still empty.
 */
@Mixin(targets = "de.cadentem.additional_attributes.compat.irons_spellbooks.ISEvents", remap = false)
public abstract class AdditionalAttributesISEventsMixin {
    @Redirect(
            method = "registerAttributes",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/MappedRegistry;freeze()Lnet/minecraft/core/Registry;"
            ),
            remap = false
    )
    private static Registry<?> peakFixes$skipPrematureAttributeFreeze(MappedRegistry<?> registry) {
        return registry;
    }
}
