package com.eldodoron.peakfixes.mixin.mekanism;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Replaces full models.replaceAll(...) scan over 100k+ baked models in Mekanism's
 * ClientRegistration.onModelBake with direct iteration over customModels.
 */
@Mixin(targets = "mekanism.client.ClientRegistration", remap = false)
public class MekanismModelBakeMixin {
    @Unique
    private static final Logger peakFixes$LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Shadow
    private static Map<ResourceLocation, ?> customModels;

    @Unique
    private static Method peakFixes$createModelMethod;
    @Unique
    private static boolean peakFixes$lookupFailed = false;

    @Unique
    private static void peakFixes$replaceIfPresent(
            Map<ModelResourceLocation, BakedModel> models,
            ModelResourceLocation key,
            Object customObj,
            ModelEvent.ModifyBakingResult event
    ) throws Exception {
        if (!models.containsKey(key)) {
            return;
        }
        BakedModel original = models.get(key);
        if (original != null) {
            BakedModel replacement = (BakedModel) peakFixes$createModelMethod.invoke(customObj, original, event);
            if (replacement != null && replacement != original) {
                models.put(key, replacement);
            }
        }
    }

    @Inject(
            method = "onModelBake(Lnet/neoforged/neoforge/client/event/ModelEvent$ModifyBakingResult;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void peakFixes$directCustomModelBake(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        if (peakFixes$lookupFailed) {
            return;
        }
        if (customModels == null || customModels.isEmpty()) {
            ci.cancel();
            return;
        }
        try {
            if (peakFixes$createModelMethod == null) {
                Class<?> iface = Class.forName(
                        "mekanism.client.ClientRegistration$CustomModelRegistryObject",
                        false,
                        MekanismModelBakeMixin.class.getClassLoader()
                );
                peakFixes$createModelMethod = iface.getMethod("createModel", BakedModel.class, ModelEvent.ModifyBakingResult.class);
            }

            Map<ModelResourceLocation, BakedModel> models = event.getModels();
            for (Map.Entry<ResourceLocation, ?> entry : customModels.entrySet()) {
                ResourceLocation id = entry.getKey();
                Object customObj = entry.getValue();

                if (BuiltInRegistries.BLOCK.containsKey(id)) {
                    Block block = BuiltInRegistries.BLOCK.get(id);
                    for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                        ModelResourceLocation stateKey = BlockModelShaper.stateToModelLocation(id, state);
                        peakFixes$replaceIfPresent(models, stateKey, customObj, event);
                    }
                }
                peakFixes$replaceIfPresent(models, ModelResourceLocation.inventory(id), customObj, event);
                peakFixes$replaceIfPresent(models, ModelResourceLocation.standalone(id), customObj, event);
            }
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$lookupFailed = true;
            peakFixes$LOGGER.warn("[PEAK Fixes] MekanismModelBakeMixin failed, falling back to vanilla: {}", t.toString());
        }
    }
}
