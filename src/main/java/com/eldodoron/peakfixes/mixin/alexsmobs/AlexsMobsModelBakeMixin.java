package com.eldodoron.peakfixes.mixin.alexsmobs;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.Map;

/**
 * Replaces full entrySet string-matching scan in Alex's Mobs ClientProxy.onBakingCompleted
 * with direct O(1) lookups for alexsmobs:ghostly_pickaxe.
 */
@Mixin(targets = "com.github.alexthe666.alexsmobs.ClientProxy", remap = false)
public class AlexsMobsModelBakeMixin {
    @Unique
    private static final Logger peakFixes$LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static final ResourceLocation peakFixes$GHOSTLY_ID = ResourceLocation.fromNamespaceAndPath("alexsmobs", "ghostly_pickaxe");

    @Unique
    private static Constructor<?> peakFixes$bakedModelCtor;
    @Unique
    private static boolean peakFixes$ctorFailed = false;

    @Inject(method = "onBakingCompleted", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$directGhostlyPickaxeLookup(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        if (peakFixes$ctorFailed) {
            return;
        }
        try {
            if (peakFixes$bakedModelCtor == null) {
                Class<?> modelCls = Class.forName(
                        "com.github.alexthe666.alexsmobs.client.render.item.GhostlyPickaxeBakedModel",
                        false,
                        AlexsMobsModelBakeMixin.class.getClassLoader()
                );
                peakFixes$bakedModelCtor = modelCls.getConstructor(BakedModel.class);
            }

            Map<ModelResourceLocation, BakedModel> models = event.getModels();
            ModelResourceLocation[] keys = {
                    ModelResourceLocation.inventory(peakFixes$GHOSTLY_ID),
                    ModelResourceLocation.standalone(peakFixes$GHOSTLY_ID),
                    new ModelResourceLocation(peakFixes$GHOSTLY_ID, "")
            };
            for (ModelResourceLocation key : keys) {
                if (!models.containsKey(key)) {
                    continue;
                }
                BakedModel original = models.get(key);
                if (original != null) {
                    models.put(key, (BakedModel) peakFixes$bakedModelCtor.newInstance(original));
                }
            }
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$ctorFailed = true;
            peakFixes$LOGGER.warn("[PEAK Fixes] AlexsMobsModelBakeMixin failed, falling back to vanilla: {}", t.toString());
        }
    }
}
