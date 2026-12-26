package com.eldodoron.peakfixes.mixin.vanillabackport;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.Map;

/**
 * Replaces full entrySet iteration over all baked models (100k+ entries with
 * ModernFix dynamic resources) with direct O(1) lookups for EMISSIVE_BLOCKS.
 */
@Mixin(targets = "com.blackgear.vanillabackport.core.neoforge.emissive.EmissiveModelHandler", remap = false)
public class VanillaBackportEmissiveModelMixin {
    @Unique
    private static final Logger peakFixes$LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Shadow
    private static String[] EMISSIVE_BLOCKS;

    @Unique
    private static Constructor<?> peakFixes$wrapperCtor;
    @Unique
    private static boolean peakFixes$ctorFailed = false;

    @Inject(method = "onModelBake", at = @At("HEAD"), cancellable = true)
    private static void peakFixes$directLookupModelBake(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        if (peakFixes$ctorFailed || EMISSIVE_BLOCKS == null) {
            return;
        }
        try {
            if (peakFixes$wrapperCtor == null) {
                Class<?> wrapperCls = Class.forName(
                        "com.blackgear.vanillabackport.core.neoforge.emissive.EmissiveModelWrapper",
                        false,
                        VanillaBackportEmissiveModelMixin.class.getClassLoader()
                );
                peakFixes$wrapperCtor = wrapperCls.getConstructor(BakedModel.class, BakedModel.class);
            }

            Map<ModelResourceLocation, BakedModel> models = event.getModels();
            for (String blockName : EMISSIVE_BLOCKS) {
                ModelResourceLocation emissiveKey = ModelResourceLocation.standalone(
                        ResourceLocation.withDefaultNamespace("block/" + blockName + "_emissive")
                );
                if (!models.containsKey(emissiveKey)) {
                    continue;
                }
                BakedModel emissiveModel = models.get(emissiveKey);
                if (emissiveModel == null) {
                    continue;
                }

                ModelResourceLocation[] targets = {
                        new ModelResourceLocation(ResourceLocation.withDefaultNamespace("block/" + blockName), ""),
                        new ModelResourceLocation(ResourceLocation.withDefaultNamespace(blockName), "")
                };
                for (ModelResourceLocation targetKey : targets) {
                    if (!models.containsKey(targetKey)) {
                        continue;
                    }
                    BakedModel baseModel = models.get(targetKey);
                    if (baseModel != null) {
                        BakedModel wrapped = (BakedModel) peakFixes$wrapperCtor.newInstance(baseModel, emissiveModel);
                        models.put(targetKey, wrapped);
                    }
                }
            }
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$ctorFailed = true;
            peakFixes$LOGGER.warn("[PEAK Fixes] VanillaBackportEmissiveModelMixin failed, falling back to vanilla: {}", t.toString());
        }
    }
}
