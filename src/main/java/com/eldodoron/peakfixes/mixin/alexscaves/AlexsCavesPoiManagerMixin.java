package com.eldodoron.peakfixes.mixin.alexscaves;

import com.eldodoron.peakfixes.compat.AlexsCavesMagnetCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Invalidates {@link AlexsCavesMagnetCache} whenever an Alex's Caves magnet POI
 * is added or removed.
 */
@Mixin(PoiManager.class)
public abstract class AlexsCavesPoiManagerMixin {
    @Inject(method = "add", at = @At("HEAD"))
    private void peakFixes$onPoiAdd(BlockPos pos, Holder<PoiType> poiType, CallbackInfo ci) {
        if (AlexsCavesMagnetCache.isMagnetPoi(poiType)) {
            AlexsCavesMagnetCache.invalidateAround((PoiManager) (Object) this, pos);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void peakFixes$onPoiRemove(BlockPos pos, CallbackInfo ci) {
        PoiManager self = (PoiManager) (Object) this;
        self.getType(pos).ifPresent(holder -> {
            if (AlexsCavesMagnetCache.isMagnetPoi(holder)) {
                AlexsCavesMagnetCache.invalidateAround(self, pos);
            }
        });
    }
}
