package com.eldodoron.peakfixes.mixin.alexscaves;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Replaces the full models.keySet() stream scan in Alex's Caves ClientProxy.bakeModels
 * with direct registry-driven lookups matching FULLBRIGHTS prefixes.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.client.ClientProxy", remap = false)
public class AlexsCavesModelBakeMixin {
    @Unique
    private static final Logger peakFixes$LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Shadow
    private static List<String> FULLBRIGHTS;

    @Unique
    private static Constructor<?> peakFixes$fullbrightCtor;
    @Unique
    private static Field peakFixes$emissiveFlagField;
    @Unique
    private static Method peakFixes$configGetMethod;
    @Unique
    private static boolean peakFixes$lookupFailed = false;

    @Unique
    private static boolean peakFixes$matchesFullbright(ResourceLocation id) {
        if (FULLBRIGHTS == null || FULLBRIGHTS.isEmpty()) {
            return false;
        }
        String idStr = id.toString();
        for (int i = 0; i < FULLBRIGHTS.size(); i++) {
            if (idStr.startsWith(FULLBRIGHTS.get(i))) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private static boolean peakFixes$wrapIfPresent(
            Map<ModelResourceLocation, BakedModel> models,
            ModelResourceLocation key,
            Set<ModelResourceLocation> seen
    ) throws Exception {
        if (!seen.add(key) || !models.containsKey(key)) {
            return false;
        }
        BakedModel original = models.get(key);
        if (original != null) {
            models.put(key, (BakedModel) peakFixes$fullbrightCtor.newInstance(original));
            return true;
        }
        return false;
    }

    @Inject(method = "bakeModels", at = @At("HEAD"), cancellable = true)
    private void peakFixes$directFullbrightModelBake(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        if (peakFixes$lookupFailed) {
            return;
        }
        try {
            if (peakFixes$fullbrightCtor == null) {
                ClassLoader cl = AlexsCavesModelBakeMixin.class.getClassLoader();
                Class<?> modelCls = Class.forName(
                        "com.github.alexmodguy.alexscaves.client.model.baked.BakedModelShadeLayerFullbright",
                        false,
                        cl
                );
                peakFixes$fullbrightCtor = modelCls.getConstructor(BakedModel.class);

                Class<?> acCls = Class.forName("com.github.alexmodguy.alexscaves.AlexsCaves", false, cl);
                Object clientCfg = acCls.getField("CLIENT_CONFIG").get(null);
                peakFixes$emissiveFlagField = clientCfg.getClass().getField("emissiveBlockModels");
                Object boolVal = peakFixes$emissiveFlagField.get(clientCfg);
                peakFixes$configGetMethod = boolVal.getClass().getMethod("get");
            }

            Class<?> acCls = Class.forName("com.github.alexmodguy.alexscaves.AlexsCaves", false, AlexsCavesModelBakeMixin.class.getClassLoader());
            Object clientCfg = acCls.getField("CLIENT_CONFIG").get(null);
            Object boolVal = peakFixes$emissiveFlagField.get(clientCfg);
            if (!Boolean.TRUE.equals(peakFixes$configGetMethod.invoke(boolVal))) {
                ci.cancel();
                return;
            }

            long startMs = System.currentTimeMillis();
            Map<ModelResourceLocation, BakedModel> models = event.getModels();
            Set<ModelResourceLocation> seen = new HashSet<>();
            int wrapped = 0;

            for (Map.Entry<ResourceKey<Block>, Block> entry : BuiltInRegistries.BLOCK.entrySet()) {
                ResourceLocation id = entry.getKey().location();
                if (!"alexscaves".equals(id.getNamespace()) || !peakFixes$matchesFullbright(id)) {
                    continue;
                }
                for (BlockState state : entry.getValue().getStateDefinition().getPossibleStates()) {
                    if (peakFixes$wrapIfPresent(models, BlockModelShaper.stateToModelLocation(id, state), seen)) {
                        wrapped++;
                    }
                }
                if (peakFixes$wrapIfPresent(models, ModelResourceLocation.inventory(id), seen)) {
                    wrapped++;
                }
            }

            for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
                if (!"alexscaves".equals(id.getNamespace()) || !peakFixes$matchesFullbright(id)) {
                    continue;
                }
                if (peakFixes$wrapIfPresent(models, ModelResourceLocation.inventory(id), seen)) {
                    wrapped++;
                }
            }

            long elapsedMs = System.currentTimeMillis() - startMs;
            peakFixes$LOGGER.info("[PEAK Fixes] Alex's Caves emissive block models wrapped ({}) in {} ms.", wrapped, elapsedMs);
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$lookupFailed = true;
            peakFixes$LOGGER.warn("[PEAK Fixes] AlexsCavesModelBakeMixin failed, falling back to vanilla: {}", t.toString());
        }
    }
}
