package com.eldodoron.peakfixes.compat;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Climate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MethodHandle bridge for Biolith's {@code BiolithFittestNodes} and vanilla's
 * {@code Climate.RTree.search} so single-nearest biome lookups bypass Biolith's
 * allocating two-best traversal whenever sub-biome border blending is unused.
 */
public final class BiolithFastSearchHelper {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static volatile boolean initDone = false;
    private static final AtomicBoolean LOGGED_ERROR = new AtomicBoolean(false);

    private static volatile boolean available = false;
    private static volatile MethodHandle fittestNodesCtor;
    private static volatile MethodHandle vanillaSearch;
    private static volatile MethodHandle fallbackSearchTreeGet;
    private static volatile Map<?, ?> overworldSubBiomes;
    private static volatile Map<?, ?> netherSubBiomes;
    private static volatile Map<?, ?> overworldReplacements;
    private static volatile Map<?, ?> netherReplacements;

    private BiolithFastSearchHelper() {}

    private static synchronized void ensureInit() {
        if (initDone) {
            return;
        }
        try {
            Class<?> rtreeCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree");
            Class<?> metricCls = Class.forName("net.minecraft.world.level.biome.Climate$DistanceMetric");

            Method fallbackMethod = rtreeCls.getDeclaredMethod("biolith$searchTreeGet", Climate.TargetPoint.class, metricCls);
            fallbackMethod.setAccessible(true);
            fallbackSearchTreeGet = MethodHandles.lookup()
                    .unreflect(fallbackMethod)
                    .asType(MethodType.methodType(Object.class, Object.class, Climate.TargetPoint.class, Object.class));

            Class<?> leafCls = Class.forName("net.minecraft.world.level.biome.Climate$RTree$Leaf");
            Class<?> fittestCls = Class.forName("com.terraformersmc.biolith.api.biome.BiolithFittestNodes");

            Constructor<?> ctor = fittestCls.getConstructor(leafCls, long.class);
            fittestNodesCtor = MethodHandles.lookup()
                    .unreflectConstructor(ctor)
                    .asType(MethodType.methodType(Object.class, Object.class, long.class));

            Method searchMethod = rtreeCls.getDeclaredMethod("search", Climate.TargetPoint.class, metricCls);
            searchMethod.setAccessible(true);
            vanillaSearch = MethodHandles.lookup()
                    .unreflect(searchMethod)
                    .asType(MethodType.methodType(Object.class, Object.class, Climate.TargetPoint.class, Object.class));

            Class<?> coordCls = Class.forName("com.terraformersmc.biolith.impl.biome.BiomeCoordinator");
            Class<?> dimBaseCls = Class.forName("com.terraformersmc.biolith.impl.biome.DimensionBiomePlacement");
            Field owField = coordCls.getField("OVERWORLD");
            Field neField = coordCls.getField("NETHER");
            Field subField = dimBaseCls.getDeclaredField("subBiomeRequests");
            Field repField = dimBaseCls.getDeclaredField("replacementRequests");
            subField.setAccessible(true);
            repField.setAccessible(true);

            Object ow = owField.get(null);
            Object ne = neField.get(null);
            overworldSubBiomes = (Map<?, ?>) subField.get(ow);
            netherSubBiomes = (Map<?, ?>) subField.get(ne);
            overworldReplacements = (Map<?, ?>) repField.get(ow);
            netherReplacements = (Map<?, ?>) repField.get(ne);
            available = true;
            LOGGER.info("[PEAK Fixes] Biolith fast biome search bridge ready (owSub={}, neSub={}).",
                    overworldSubBiomes != null ? overworldSubBiomes.size() : -1,
                    netherSubBiomes != null ? netherSubBiomes.size() : -1);
        } catch (Throwable t) {
            available = false;
            logOnce("Failed to initialize Biolith fast biome search bridge", t);
        } finally {
            initDone = true;
        }
    }

    private static boolean needsPenultimate(Object value) {
        Map<?, ?> owSub = overworldSubBiomes;
        Map<?, ?> neSub = netherSubBiomes;
        boolean hasOwSub = owSub != null && !owSub.isEmpty();
        boolean hasNeSub = neSub != null && !neSub.isEmpty();
        if (!hasOwSub && !hasNeSub) {
            return false;
        }
        if (!(value instanceof Holder<?> holder)) {
            return true;
        }
        Optional<? extends ResourceKey<?>> keyOpt = holder.unwrapKey();
        if (keyOpt.isEmpty()) {
            return true;
        }
        ResourceKey<?> key = keyOpt.get();
        if (hasOwSub && (owSub.containsKey(key) || (overworldReplacements != null && overworldReplacements.containsKey(key)))) {
            return true;
        }
        if (hasNeSub && (neSub.containsKey(key) || (netherReplacements != null && netherReplacements.containsKey(key)))) {
            return true;
        }
        return false;
    }

    public static Object fastSearchTreeGet(
            Object tree,
            Climate.TargetPoint target,
            Object metric
    ) {
        if (!initDone) {
            ensureInit();
        }
        if (!available) {
            return invokeFallback(tree, target, metric);
        }
        try {
            Object value = vanillaSearch.invokeExact(tree, target, metric);
            if (!needsPenultimate(value)) {
                Object leaf = ((PeakClimateRTree) tree).peakFixes$getLastLeaf();
                if (leaf != null) {
                    return fittestNodesCtor.invokeExact(leaf, 0L);
                }
            }
            return invokeFallback(tree, target, metric);
        } catch (Throwable t) {
            logOnce("Biolith fast biome search failed; falling back", t);
            return invokeFallback(tree, target, metric);
        }
    }

    private static Object invokeFallback(
            Object tree,
            Climate.TargetPoint target,
            Object metric
    ) {
        try {
            return fallbackSearchTreeGet.invokeExact(tree, target, metric);
        } catch (Throwable t) {
            throw new RuntimeException("Failed invoking Biolith biolith$searchTreeGet fallback", t);
        }
    }

    private static void logOnce(String msg, Throwable t) {
        if (LOGGED_ERROR.compareAndSet(false, true)) {
            LOGGER.warn("[PEAK Fixes] {}: {}", msg, t.toString(), t);
        }
    }
}
