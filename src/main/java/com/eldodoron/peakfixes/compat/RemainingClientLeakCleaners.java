package com.eldodoron.peakfixes.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Releases stale client references retained across dimension changes and disconnect by
 * Touch'n Motion ({@code EntityStates}), Perception ({@code ShakeManager.SHAKES}),
 * EMF Compat: Core ({@code SubLevelHeight.RIDES}), Flywheel ({@code LevelAttached}),
 * Immersive Engineering ({@code GlobalWireNetwork.lastClientNet}), FancyMenu
 * ({@code ScreenCustomizationLayer} widget caches), Sophisticated Core
 * ({@code LinkerCraftingDiagnostics.lastRequestedMenu}), and Sounds
 * ({@code MixinStatics.CURRENT_SLOT} / {@code DELETE_ITEM_SLOT}).
 */
public final class RemainingClientLeakCleaners {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    // Touch'n Motion
    private static volatile boolean tnmResolved = false;
    private static volatile boolean tnmDisabled = false;
    private static Method tnmClearAllMethod;

    // Perception
    private static volatile boolean perceptionResolved = false;
    private static volatile boolean perceptionDisabled = false;
    private static Field perceptionShakesField;
    private static Field perceptionShakeSourceField;
    private static Class<?> perceptionEntityShakeSourceClass;
    private static Method perceptionGetSourceMethod;

    // EMF Compat: Core
    private static volatile boolean emfResolved = false;
    private static volatile boolean emfDisabled = false;
    private static Field emfRidesField;
    private static Field emfRideLevelField;

    // Flywheel
    private static volatile boolean flywheelResolved = false;
    private static volatile boolean flywheelDisabled = false;
    private static Method flywheelInvalidateLevelMethod;
    private static Field flywheelAllField;
    private static Field flywheelCacheField;
    private static Method flywheelRemoveMethod;
    private static Method guavaCacheAsMapMethod;

    // Immersive Engineering
    private static volatile boolean ieResolved = false;
    private static volatile boolean ieDisabled = false;
    private static Field ieLastClientWorldField;
    private static Field ieLastClientNetField;

    // FancyMenu
    private static volatile boolean fmResolved = false;
    private static volatile boolean fmDisabled = false;
    private static Field fmLayersField;
    private static Method fmGetActiveLayerMethod;
    private static Field fmAllElementsField;
    private static Field fmVanillaWidgetElementsField;
    private static Field fmCachedWidgetMetasField;
    private static Field fmCachedTabNavBarField;
    private static Class<?> fmVanillaWidgetElementClass;

    // Sophisticated Core
    private static volatile boolean scResolved = false;
    private static volatile boolean scDisabled = false;
    private static Field scLastRequestedMenuField;
    private static Field scLastRequestedContainerIdField;
    private static Field scLastRequestedSignatureField;
    private static Field scDiagnosticsField;

    // Sounds
    private static volatile boolean soundsResolved = false;
    private static volatile boolean soundsDisabled = false;
    private static Field soundsCurrentSlotField;
    private static Field soundsDeleteItemSlotField;

    private RemainingClientLeakCleaners() {}

    private static synchronized void resolveTnm() {
        if (tnmResolved || tnmDisabled) {
            return;
        }
        try {
            Class<?> entityStatesClass = Class.forName("strm.touchnmotion.interaction.EntityStates");
            tnmClearAllMethod = entityStatesClass.getMethod("clearAll");
            tnmResolved = true;
        } catch (Throwable t) {
            tnmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Touch'n Motion EntityStates leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearTouchNMotionStates() {
        if (tnmDisabled) {
            return;
        }
        if (!tnmResolved) {
            resolveTnm();
            if (tnmDisabled) {
                return;
            }
        }
        try {
            tnmClearAllMethod.invoke(null);
        } catch (Throwable t) {
            tnmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Touch'n Motion EntityStates leak cleanup (invocation failed): {}", t.toString());
        }
    }

    private static synchronized void resolvePerception() {
        if (perceptionResolved || perceptionDisabled) {
            return;
        }
        try {
            Class<?> managerClass = Class.forName("it.hurts.octostudios.perception.common.modules.shake.ShakeManager");
            perceptionShakesField = managerClass.getField("SHAKES");

            Class<?> shakeClass = Class.forName("it.hurts.octostudios.perception.common.modules.shake.Shake");
            perceptionShakeSourceField = shakeClass.getDeclaredField("source");
            perceptionShakeSourceField.setAccessible(true);

            perceptionEntityShakeSourceClass =
                    Class.forName("it.hurts.octostudios.perception.common.modules.shake.data.EntityShakeSource");
            perceptionGetSourceMethod = perceptionEntityShakeSourceClass.getMethod("getSource");

            perceptionResolved = true;
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearPerceptionShakesForLevel(ClientLevel unloaded) {
        if (perceptionDisabled || unloaded == null) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes == null || shakes.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = shakes.entrySet().iterator();
            while (it.hasNext()) {
                Object shake = it.next().getValue();
                Entity entity = extractShakeEntity(shake);
                if (entity != null && entity.level() == unloaded) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale Perception shake reference(s) on level unload.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearPerceptionShakesForPlayer(Entity oldPlayer) {
        if (perceptionDisabled || oldPlayer == null) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes == null || shakes.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = shakes.entrySet().iterator();
            while (it.hasNext()) {
                Object shake = it.next().getValue();
                if (extractShakeEntity(shake) == oldPlayer) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale Perception shake reference(s) on player clone.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (clone purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearAllPerceptionShakes() {
        if (perceptionDisabled) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes != null && !shakes.isEmpty()) {
                int removed = shakes.size();
                shakes.clear();
                LOGGER.info("[PEAK Fixes] Cleared {} Perception shake reference(s) on logout.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (logout purge failed): {}", t.toString());
        }
    }

    private static Entity extractShakeEntity(Object shake) throws Exception {
        if (shake == null) {
            return null;
        }
        Object source = perceptionShakeSourceField.get(shake);
        if (source == null || !perceptionEntityShakeSourceClass.isInstance(source)) {
            return null;
        }
        Object entity = perceptionGetSourceMethod.invoke(source);
        return (entity instanceof Entity e) ? e : null;
    }

    private static synchronized void resolveEmf() {
        if (emfResolved || emfDisabled) {
            return;
        }
        try {
            Class<?> subLevelHeightClass = Class.forName("strm.emfcompat.core.SubLevelHeight");
            emfRidesField = subLevelHeightClass.getDeclaredField("RIDES");
            emfRidesField.setAccessible(true);

            Class<?> rideClass = Class.forName("strm.emfcompat.core.SubLevelHeight$Ride");
            emfRideLevelField = rideClass.getDeclaredField("level");
            emfRideLevelField.setAccessible(true);

            emfResolved = true;
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearEmfRidesForLevel(ClientLevel unloaded) {
        if (emfDisabled || unloaded == null) {
            return;
        }
        if (!emfResolved) {
            resolveEmf();
            if (emfDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> rides = (Map<Object, Object>) emfRidesField.get(null);
            if (rides == null || rides.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = rides.entrySet().iterator();
            while (it.hasNext()) {
                Object ride = it.next().getValue();
                if (ride != null && emfRideLevelField.get(ride) == unloaded) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale EMF Compat SubLevelHeight entry(s) on level unload.", removed);
            }
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void sweepStaleEmfRides(ClientLevel activeLevel) {
        if (emfDisabled) {
            return;
        }
        if (!emfResolved) {
            resolveEmf();
            if (emfDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> rides = (Map<Object, Object>) emfRidesField.get(null);
            if (rides == null || rides.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = rides.entrySet().iterator();
            while (it.hasNext()) {
                Object ride = it.next().getValue();
                if (ride != null && emfRideLevelField.get(ride) instanceof ClientLevel cl && cl != activeLevel) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Swept {} stale EMF Compat SubLevelHeight entry(s).", removed);
            }
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (sweep failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearAllEmfRides() {
        if (emfDisabled) {
            return;
        }
        if (!emfResolved) {
            resolveEmf();
            if (emfDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> rides = (Map<Object, Object>) emfRidesField.get(null);
            if (rides != null && !rides.isEmpty()) {
                int removed = rides.size();
                rides.clear();
                LOGGER.info("[PEAK Fixes] Cleared {} EMF Compat SubLevelHeight entry(s) on logout.", removed);
            }
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (logout purge failed): {}", t.toString());
        }
    }

    private static synchronized void resolveFlywheel() {
        if (flywheelResolved || flywheelDisabled) {
            return;
        }
        try {
            Class<?> levelAttachedClass = Class.forName("dev.engine_room.flywheel.lib.util.LevelAttached");
            flywheelInvalidateLevelMethod = levelAttachedClass.getMethod("invalidateLevel", LevelAccessor.class);
            flywheelAllField = levelAttachedClass.getDeclaredField("ALL");
            flywheelAllField.setAccessible(true);
            flywheelCacheField = levelAttachedClass.getDeclaredField("cache");
            flywheelCacheField.setAccessible(true);
            flywheelRemoveMethod = levelAttachedClass.getMethod("remove", LevelAccessor.class);
            guavaCacheAsMapMethod = Class.forName("com.google.common.cache.Cache").getMethod("asMap");
            flywheelResolved = true;
        } catch (Throwable t) {
            flywheelDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Flywheel LevelAttached leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearFlywheelForLevel(ClientLevel unloaded) {
        if (flywheelDisabled || unloaded == null) {
            return;
        }
        if (!flywheelResolved) {
            resolveFlywheel();
            if (flywheelDisabled) {
                return;
            }
        }
        try {
            flywheelInvalidateLevelMethod.invoke(null, unloaded);
        } catch (Throwable t) {
            flywheelDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Flywheel LevelAttached leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void sweepStaleFlywheelClientLevels(ClientLevel activeLevel) {
        if (flywheelDisabled) {
            return;
        }
        if (!flywheelResolved) {
            resolveFlywheel();
            if (flywheelDisabled) {
                return;
            }
        }
        try {
            Collection<?> all = (Collection<?>) flywheelAllField.get(null);
            if (all == null) {
                return;
            }
            int removed = 0;
            for (Object refObj : all) {
                if (!(refObj instanceof WeakReference<?> weak)) {
                    continue;
                }
                Object levelAttached = weak.get();
                if (levelAttached == null) {
                    continue;
                }
                Object cacheObj = flywheelCacheField.get(levelAttached);
                if (cacheObj == null) {
                    continue;
                }
                Map<Object, Object> asMap = (Map<Object, Object>) guavaCacheAsMapMethod.invoke(cacheObj);
                if (asMap == null || asMap.isEmpty()) {
                    continue;
                }
                List<LevelAccessor> staleKeys = null;
                for (Object key : new ArrayList<>(asMap.keySet())) {
                    if (key instanceof ClientLevel clientLevel && clientLevel != activeLevel) {
                        if (staleKeys == null) {
                            staleKeys = new ArrayList<>();
                        }
                        staleKeys.add(clientLevel);
                    }
                }
                if (staleKeys != null) {
                    for (LevelAccessor stale : staleKeys) {
                        flywheelRemoveMethod.invoke(levelAttached, stale);
                        removed++;
                    }
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Swept {} stale Flywheel LevelAttached ClientLevel entry(s).", removed);
            }
        } catch (Throwable t) {
            flywheelDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Flywheel LevelAttached leak cleanup (sweep failed): {}", t.toString());
        }
    }

    private static synchronized void resolveIe() {
        if (ieResolved || ieDisabled) {
            return;
        }
        try {
            Class<?> wireNetClass = Class.forName("blusunrize.immersiveengineering.api.wires.GlobalWireNetwork");
            ieLastClientWorldField = wireNetClass.getDeclaredField("lastClientWorld");
            ieLastClientWorldField.setAccessible(true);
            ieLastClientNetField = wireNetClass.getDeclaredField("lastClientNet");
            ieLastClientNetField.setAccessible(true);
            ieResolved = true;
        } catch (Throwable t) {
            ieDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Immersive Engineering wire network leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearIeClientWireNetwork(ClientLevel unloaded) {
        if (ieDisabled) {
            return;
        }
        if (!ieResolved) {
            resolveIe();
            if (ieDisabled) {
                return;
            }
        }
        try {
            Object cachedNet = ieLastClientNetField.get(null);
            if (cachedNet == null) {
                return;
            }
            Object refObj = ieLastClientWorldField.get(null);
            Object currentWorld = (refObj instanceof WeakReference<?> weak) ? weak.get() : null;
            if (unloaded == null || currentWorld == unloaded || currentWorld == null) {
                ieLastClientNetField.set(null, null);
                ieLastClientWorldField.set(null, new WeakReference<>(null));
                LOGGER.info("[PEAK Fixes] Cleared stale Immersive Engineering client wire network cache.");
            }
        } catch (Throwable t) {
            ieDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Immersive Engineering wire network leak cleanup (purge failed): {}", t.toString());
        }
    }

    private static synchronized void resolveFancyMenu() {
        if (fmResolved || fmDisabled) {
            return;
        }
        try {
            Class<?> handlerClass = Class.forName("de.keksuccino.fancymenu.customization.layer.ScreenCustomizationLayerHandler");
            fmLayersField = handlerClass.getDeclaredField("LAYERS");
            fmLayersField.setAccessible(true);
            fmGetActiveLayerMethod = handlerClass.getMethod("getActiveLayer");

            Class<?> layerClass = Class.forName("de.keksuccino.fancymenu.customization.layer.ScreenCustomizationLayer");
            fmAllElementsField = layerClass.getField("allElements");
            fmVanillaWidgetElementsField = layerClass.getField("vanillaWidgetElements");
            fmCachedWidgetMetasField = layerClass.getField("cachedScreenWidgetMetas");
            fmCachedTabNavBarField = layerClass.getField("cachedTabNavigationBar");

            fmVanillaWidgetElementClass = Class.forName(
                    "de.keksuccino.fancymenu.customization.element.elements.button.vanillawidget.VanillaWidgetElement");
            fmResolved = true;
        } catch (Throwable t) {
            fmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling FancyMenu widget cache leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearFancyMenuStaleWidgetCaches() {
        if (fmDisabled) {
            return;
        }
        if (!fmResolved) {
            resolveFancyMenu();
            if (fmDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> layers = (Map<Object, Object>) fmLayersField.get(null);
            if (layers == null || layers.isEmpty()) {
                return;
            }
            Object activeLayer = (Minecraft.getInstance().screen != null) ? fmGetActiveLayerMethod.invoke(null) : null;
            int cleared = 0;
            for (Object layer : new ArrayList<>(layers.values())) {
                if (layer == null || layer == activeLayer) {
                    continue;
                }
                List<Object> allElements = (List<Object>) fmAllElementsField.get(layer);
                if (allElements != null && !allElements.isEmpty()) {
                    Iterator<Object> it = allElements.iterator();
                    while (it.hasNext()) {
                        if (fmVanillaWidgetElementClass.isInstance(it.next())) {
                            it.remove();
                            cleared++;
                        }
                    }
                }
                List<Object> vanillaWidgets = (List<Object>) fmVanillaWidgetElementsField.get(layer);
                if (vanillaWidgets != null && !vanillaWidgets.isEmpty()) {
                    cleared += vanillaWidgets.size();
                    vanillaWidgets.clear();
                }
                List<Object> widgetMetas = (List<Object>) fmCachedWidgetMetasField.get(layer);
                if (widgetMetas != null && !widgetMetas.isEmpty()) {
                    cleared += widgetMetas.size();
                    widgetMetas.clear();
                }
                if (fmCachedTabNavBarField.get(layer) != null) {
                    fmCachedTabNavBarField.set(layer, null);
                    cleared++;
                }
            }
            if (cleared > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale FancyMenu widget cache entry(s) from inactive screen layers.", cleared);
            }
        } catch (Throwable t) {
            fmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling FancyMenu widget cache leak cleanup (purge failed): {}", t.toString());
        }
    }

    private static synchronized void resolveSophisticatedCore() {
        if (scResolved || scDisabled) {
            return;
        }
        try {
            Class<?> diagClass = Class.forName("net.p3pp3rf1y.sophisticatedcore.client.LinkerCraftingDiagnostics");
            try {
                scLastRequestedMenuField = diagClass.getDeclaredField("lastRequestedMenu");
            } catch (NoSuchFieldException e) {
                scDisabled = true;
                LOGGER.info("[PEAK Fixes] Sophisticated Core LinkerCraftingDiagnostics.lastRequestedMenu not present (fixed upstream); skipping cleaner.");
                return;
            }
            scLastRequestedMenuField.setAccessible(true);
            try {
                scLastRequestedContainerIdField = diagClass.getDeclaredField("lastRequestedContainerId");
                scLastRequestedContainerIdField.setAccessible(true);
            } catch (NoSuchFieldException ignored) {
                scLastRequestedContainerIdField = null;
            }
            try {
                scLastRequestedSignatureField = diagClass.getDeclaredField("lastRequestedSignature");
                scLastRequestedSignatureField.setAccessible(true);
            } catch (NoSuchFieldException ignored) {
                scLastRequestedSignatureField = null;
            }
            try {
                scDiagnosticsField = diagClass.getDeclaredField("diagnostics");
                scDiagnosticsField.setAccessible(true);
            } catch (NoSuchFieldException ignored) {
                scDiagnosticsField = null;
            }
            scResolved = true;
        } catch (Throwable t) {
            scDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Sophisticated Core LinkerCraftingDiagnostics leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearSophisticatedCoreLinkerDiagnostics() {
        if (scDisabled) {
            return;
        }
        if (!scResolved) {
            resolveSophisticatedCore();
            if (scDisabled) {
                return;
            }
        }
        try {
            if (scLastRequestedMenuField.get(null) == null) {
                return;
            }
            scLastRequestedMenuField.set(null, null);
            if (scLastRequestedContainerIdField != null) {
                scLastRequestedContainerIdField.setInt(null, -1);
            }
            if (scLastRequestedSignatureField != null) {
                scLastRequestedSignatureField.setInt(null, 0);
            }
            if (scDiagnosticsField != null) {
                Object mapObj = scDiagnosticsField.get(null);
                if (mapObj instanceof Map<?, ?> map) {
                    map.clear();
                }
            }
            LOGGER.info("[PEAK Fixes] Cleared stale Sophisticated Core LinkerCraftingDiagnostics menu reference.");
        } catch (Throwable t) {
            scDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Sophisticated Core LinkerCraftingDiagnostics leak cleanup (purge failed): {}", t.toString());
        }
    }

    private static synchronized void resolveSounds() {
        if (soundsResolved || soundsDisabled) {
            return;
        }
        try {
            Class<?> staticsClass = Class.forName("dev.imb11.sounds.util.MixinStatics");
            try {
                soundsCurrentSlotField = staticsClass.getField("CURRENT_SLOT");
            } catch (NoSuchFieldException ignored) {
                soundsCurrentSlotField = null;
            }
            try {
                soundsDeleteItemSlotField = staticsClass.getField("DELETE_ITEM_SLOT");
            } catch (NoSuchFieldException ignored) {
                soundsDeleteItemSlotField = null;
            }
            if (soundsCurrentSlotField == null && soundsDeleteItemSlotField == null) {
                soundsDisabled = true;
                LOGGER.info("[PEAK Fixes] Sounds MixinStatics slot fields not present; skipping cleaner.");
                return;
            }
            soundsResolved = true;
        } catch (Throwable t) {
            soundsDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Sounds static slot leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearSoundsStaticSlots() {
        if (soundsDisabled) {
            return;
        }
        if (!soundsResolved) {
            resolveSounds();
            if (soundsDisabled) {
                return;
            }
        }
        try {
            int cleared = 0;
            if (soundsCurrentSlotField != null && soundsCurrentSlotField.get(null) != null) {
                soundsCurrentSlotField.set(null, null);
                cleared++;
            }
            if (soundsDeleteItemSlotField != null && soundsDeleteItemSlotField.get(null) != null) {
                soundsDeleteItemSlotField.set(null, null);
                cleared++;
            }
            if (cleared > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale Sounds static slot reference(s).", cleared);
            }
        } catch (Throwable t) {
            soundsDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Sounds static slot leak cleanup (purge failed): {}", t.toString());
        }
    }
}
