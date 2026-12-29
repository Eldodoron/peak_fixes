package com.eldodoron.peakfixes.mixin.lootbeams;

import com.eldodoron.peakfixes.compat.LootBeamsFastPath;
import com.mojang.blaze3d.vertex.PoseStack;
import me.clefal.lootbeams.data.lbitementity.LBItemEntity;
import me.clefal.lootbeams.modules.Holder;
import me.clefal.lootbeams.modules.Hooker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips per-frame Loot Beams nametag event/matrix allocation when the player is not looking at
 * the dropped item (or sneaking), and immediately caches {@code RenderState.REJECT} for items
 * that fail {@code checkRenderable} even while airborne or bouncing in bubble columns.
 */
@Mixin(value = Hooker.class, remap = false)
public abstract class LootBeamsHookerFastPathMixin {
    @Shadow
    private static boolean checkRenderable(LBItemEntity item) {
        throw new AssertionError();
    }

    @Inject(method = "renderLootInformation", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$skipUnlookedLootInformation(
            double x,
            double y,
            double z,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            Holder holder,
            int light,
            LBItemEntity lbItem,
            CallbackInfo ci
    ) {
        if (LootBeamsFastPath.shouldSkipLootInformation(lbItem)) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "lootBeamEntityDispatcherHook",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/clefal/lootbeams/modules/Hooker;checkRenderable(Lme/clefal/lootbeams/data/lbitementity/LBItemEntity;)Z"
            )
    )
    private static boolean peakFixes$cacheRejectedRenderable(LBItemEntity lbItem) {
        boolean renderable = checkRenderable(lbItem);
        if (!renderable) {
            lbItem.rejectThis();
        }
        return renderable;
    }
}
