package com.eldodoron.peakfixes.mixin.placebo;

import net.minecraft.world.item.alchemy.PotionBrewing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Replaces Placebo's plain ArrayList backing in MixRegistry.makeMutable with
 * CopyOnWriteArrayList so concurrent recipe packet encoding on Netty threads
 * (for example Immersive Engineering's PotionHelper) cannot throw
 * ConcurrentModificationException during client brewing_mixes sync.
 */
@Mixin(targets = "dev.shadowsoffire.placebo.systems.mixes.MixRegistry", remap = false)
public abstract class PlaceboMixRegistryThreadSafetyMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;
    @Unique
    private static volatile Field PEAK_FIXES_CONTAINER_MIXES;
    @Unique
    private static volatile Field PEAK_FIXES_POTION_MIXES;

    @Inject(
            method = "makeMutable(Lnet/minecraft/world/item/alchemy/PotionBrewing;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void peakFixes$useCopyOnWriteLists(PotionBrewing brewing, CallbackInfo ci) {
        if (brewing == null) {
            ci.cancel();
            return;
        }
        if (PEAK_FIXES_FAILED) {
            return;
        }
        try {
            if (!PEAK_FIXES_INITIALIZED) {
                peakFixes$initReflection();
            }
            if (PEAK_FIXES_FAILED) {
                return;
            }
            synchronized (brewing) {
                List<?> containers = (List<?>) PEAK_FIXES_CONTAINER_MIXES.get(brewing);
                if (containers != null && !(containers instanceof CopyOnWriteArrayList<?>)) {
                    PEAK_FIXES_CONTAINER_MIXES.set(brewing, new CopyOnWriteArrayList<>(containers));
                }
                List<?> potions = (List<?>) PEAK_FIXES_POTION_MIXES.get(brewing);
                if (potions != null && !(potions instanceof CopyOnWriteArrayList<?>)) {
                    PEAK_FIXES_POTION_MIXES.set(brewing, new CopyOnWriteArrayList<>(potions));
                }
            }
            ci.cancel();
        } catch (Throwable t) {
            if (!PEAK_FIXES_FAILED) {
                PEAK_FIXES_FAILED = true;
                PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to convert PotionBrewing mix lists to CopyOnWriteArrayList: {}", t.getMessage());
            }
        }
    }

    @Unique
    private static synchronized void peakFixes$initReflection() {
        if (PEAK_FIXES_INITIALIZED || PEAK_FIXES_FAILED) {
            return;
        }
        try {
            Field containerMixes = PotionBrewing.class.getDeclaredField("containerMixes");
            containerMixes.setAccessible(true);
            Field potionMixes = PotionBrewing.class.getDeclaredField("potionMixes");
            potionMixes.setAccessible(true);
            PEAK_FIXES_CONTAINER_MIXES = containerMixes;
            PEAK_FIXES_POTION_MIXES = potionMixes;
            PEAK_FIXES_INITIALIZED = true;
        } catch (Throwable t) {
            PEAK_FIXES_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to resolve PotionBrewing mix fields: {}", t.getMessage());
        }
    }
}
