package com.eldodoron.peakfixes.mixin.meridian;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Routes Meridian's random_spread structure placement checks through its live
 * StructurePlacement delegate so runtime placement Mixins (Structurify,
 * Create: Structures Arise, Structure Essentials) are respected in LODs.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.bcf", remap = false)
public abstract class MeridianLiveStructurePlacementMixin {
    @Redirect(
            method = "a(Ljava/lang/String;Lcom/google/gson/JsonObject;Lcom/leclowndu93150/meridian/obf/bcc;)Lcom/leclowndu93150/meridian/obf/bcg;",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/leclowndu93150/meridian/obf/bcf;a(Ljava/lang/String;)Z"
            )
    )
    private static boolean peakFixes$useLivePlacementForRandomSpread(String placementType) {
        if ("random_spread".equals(placementType)) {
            return false;
        }
        return placementType.isEmpty() || "concentric_rings".equals(placementType);
    }
}
