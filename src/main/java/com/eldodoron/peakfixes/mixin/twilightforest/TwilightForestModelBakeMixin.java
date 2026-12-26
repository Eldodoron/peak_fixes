package com.eldodoron.peakfixes.mixin.twilightforest;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Replaces the full entrySet() scan across all 100k+ baked models in Twilight Forest's
 * bakeCustomModels with direct registry-driven lookups for matching leaves/bush/oreberry blocks.
 */
@Mixin(targets = "twilightforest.client.event.ClientRegistrationEvents", remap = false)
public class TwilightForestModelBakeMixin {
    @Unique
    private static final ThreadLocal<Map<ModelResourceLocation, BakedModel>> peakFixes$activeModels = new ThreadLocal<>();

    @Inject(method = "bakeCustomModels", at = @At("HEAD"))
    private void peakFixes$captureModels(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        peakFixes$activeModels.set(event.getModels());
    }

    @Inject(method = "bakeCustomModels", at = @At("RETURN"))
    private void peakFixes$clearModels(ModelEvent.ModifyBakingResult event, CallbackInfo ci) {
        peakFixes$activeModels.remove();
    }

    @Unique
    private static boolean peakFixes$matchesPredicate(ResourceLocation id) {
        if (!"twilightforest".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        return (path.contains("leaves") && !path.contains("dark"))
                || path.contains("_bush")
                || path.contains("_oreberry");
    }

    @Redirect(
            method = "bakeCustomModels",
            at = @At(value = "INVOKE", target = "Ljava/util/Set;stream()Ljava/util/stream/Stream;")
    )
    private Stream<Map.Entry<ModelResourceLocation, BakedModel>> peakFixes$directTwilightModelStream(
            Set<Map.Entry<ModelResourceLocation, BakedModel>> originalSet
    ) {
        Map<ModelResourceLocation, BakedModel> models = peakFixes$activeModels.get();
        if (models == null) {
            return originalSet.stream();
        }

        List<Map.Entry<ModelResourceLocation, BakedModel>> matched = new ArrayList<>();
        Set<ModelResourceLocation> seen = new HashSet<>();

        for (Map.Entry<net.minecraft.resources.ResourceKey<Block>, Block> entry : BuiltInRegistries.BLOCK.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            if (!peakFixes$matchesPredicate(id)) {
                continue;
            }
            for (BlockState state : entry.getValue().getStateDefinition().getPossibleStates()) {
                ModelResourceLocation loc = BlockModelShaper.stateToModelLocation(id, state);
                if (seen.add(loc) && models.containsKey(loc)) {
                    BakedModel model = models.get(loc);
                    if (model != null) {
                        matched.add(new AbstractMap.SimpleImmutableEntry<>(loc, model));
                    }
                }
            }
            ModelResourceLocation invLoc = ModelResourceLocation.inventory(id);
            if (seen.add(invLoc) && models.containsKey(invLoc)) {
                BakedModel model = models.get(invLoc);
                if (model != null) {
                    matched.add(new AbstractMap.SimpleImmutableEntry<>(invLoc, model));
                }
            }
        }

        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (!peakFixes$matchesPredicate(id)) {
                continue;
            }
            ModelResourceLocation invLoc = ModelResourceLocation.inventory(id);
            if (seen.add(invLoc) && models.containsKey(invLoc)) {
                BakedModel model = models.get(invLoc);
                if (model != null) {
                    matched.add(new AbstractMap.SimpleImmutableEntry<>(invLoc, model));
                }
            }
        }

        return matched.stream();
    }
}
