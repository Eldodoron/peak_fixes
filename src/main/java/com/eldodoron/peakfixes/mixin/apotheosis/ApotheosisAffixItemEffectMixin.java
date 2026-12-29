package com.eldodoron.peakfixes.mixin.apotheosis;

import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Avoids mutating or allocating NeoForge's {@code AttachmentHolder} map on every dropped
 * {@code ItemEntity} every frame when Apotheosis {@code AffixItemEffectRenderer} resets
 * {@code AFFIX_EFFECT_RENDER_STARTED} to {@code false} for items where it is already absent or {@code false}.
 */
@Mixin(targets = "dev.shadowsoffire.apotheosis.client.AffixItemEffectRenderer", remap = false)
public abstract class ApotheosisAffixItemEffectMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/item/ItemEntity;setData(Lnet/neoforged/neoforge/attachment/AttachmentType;Ljava/lang/Object;)Ljava/lang/Object;"
            )
    )
    private static Object peakFixes$skipRedundantFalseAttachment(ItemEntity item, AttachmentType type, Object value) {
        if (Boolean.FALSE.equals(value) && (!item.hasData(type) || Boolean.FALSE.equals(item.getData(type)))) {
            return Boolean.FALSE;
        }
        return item.setData(type, value);
    }
}
