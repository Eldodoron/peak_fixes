package com.eldodoron.peakfixes.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Releases stale boss entity references cached inside singleton entity renderers on dimension
 * unload and logout:
 * <ul>
 *   <li>Cataclysm {@code Wadjet_Model.tail} (LionfishAPI {@code DynamicChain.entity})</li>
 *   <li>Mowzie's Mobs {@code ModelNaga.tail} ({@code DynamicChain.entity})</li>
 *   <li>Bosses of Mass Destruction {@code GauntletEnergyRenderer.gauntletEntity} / {@code geoModelProvider}</li>
 * </ul>
 */
public final class BossRendererLeakCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static final String WADJET_RENDERER = "com.github.L_Ender.cataclysm.client.render.entity.Wadjet_Renderer";
    private static final String NAGA_RENDERER = "com.bobmowzie.mowziesmobs.client.render.entity.RenderNaga";
    private static final String MOWZIE_RENDERER_PREFIX = "com.bobmowzie.mowziesmobs.client.render.entity.";
    private static final String GECKO_ITEM_LAYER = "com.bobmowzie.mowziesmobs.client.render.entity.layer.GeckoItemlayer";
    private static final String BOMD_GEO_RENDERER = "com.cerbon.bosses_of_mass_destruction.entity.util.SimpleLivingGeoRenderer";
    private static final String BOMD_PACKAGE_PREFIX = "com.cerbon.bosses_of_mass_destruction.entity.custom.";
    private static final String LOOTBEAMS_CACHE_CLASS = "me.clefal.lootbeams.data.lbitementity.LBItemEntityCache";

    private static volatile boolean disabled = false;
    private static volatile boolean lootBeamsResolved = false;
    private static volatile boolean lootBeamsDisabled = false;
    private static Field lootBeamsCacheField;
    private static java.lang.reflect.Method guavaInvalidateAllMethod;

    private BossRendererLeakCleaner() {}

    public static void clearForLevel(ClientLevel unloaded) {
        if (unloaded == null) {
            return;
        }
        int cleared = scan(unloaded, null, false);
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} stale boss renderer entity reference(s) on level unload.", cleared);
        }
    }

    public static void sweepStaleLevels(ClientLevel activeLevel) {
        int cleared = scan(null, activeLevel, false);
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Swept {} stale boss renderer entity reference(s).", cleared);
        }
    }

    public static void clearAll() {
        int cleared = scan(null, null, true);
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} boss renderer entity reference(s) on logout.", cleared);
        }
    }

    private static int scan(ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        if (disabled) {
            return 0;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) {
                return 0;
            }
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            if (dispatcher == null) {
                return 0;
            }
            Map<?, ?> renderers = getRenderersMap(dispatcher);
            if (renderers == null || renderers.isEmpty()) {
                return 0;
            }
            int cleared = 0;
            for (Object renderer : renderers.values()) {
                if (renderer == null) {
                    continue;
                }
                String cls = renderer.getClass().getName();
                if (WADJET_RENDERER.equals(cls) || NAGA_RENDERER.equals(cls)) {
                    cleared += clearDynamicChainModel(renderer, unloaded, activeLevel, clearAll);
                } else if (BOMD_GEO_RENDERER.equals(cls)) {
                    cleared += clearBomdGeoRenderer(renderer, unloaded, activeLevel, clearAll);
                }
                if (cls.startsWith(MOWZIE_RENDERER_PREFIX)) {
                    cleared += clearMowzieRendererFields(renderer, unloaded, activeLevel, clearAll);
                }
            }
            if (unloaded != null || clearAll) {
                cleared += clearLootBeamsCache();
            }
            return cleared;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling boss renderer leak cleanup: {}", t.toString());
            return 0;
        }
    }

    private static Map<?, ?> getRenderersMap(EntityRenderDispatcher dispatcher) throws IllegalAccessException {
        try {
            Field f = EntityRenderDispatcher.class.getDeclaredField("renderers");
            f.setAccessible(true);
            Object value = f.get(dispatcher);
            return (value instanceof Map<?, ?> map) ? map : null;
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private static int clearDynamicChainModel(Object renderer, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        int cleared = 0;
        if (renderer instanceof LivingEntityRenderer<?, ?> living) {
            cleared += clearTailField(living.getModel(), unloaded, activeLevel, clearAll);
        }
        Object defaultModel = getDeclaredFieldValue(renderer, "defaultModel");
        if (defaultModel != null && (!(renderer instanceof LivingEntityRenderer<?, ?> living) || defaultModel != living.getModel())) {
            cleared += clearTailField(defaultModel, unloaded, activeLevel, clearAll);
        }
        return cleared;
    }

    private static int clearTailField(Object model, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        if (model == null) {
            return 0;
        }
        try {
            Field tailField = findField(model.getClass(), "tail");
            if (tailField == null) {
                return 0;
            }
            tailField.setAccessible(true);
            Object chain = tailField.get(model);
            if (chain == null) {
                return 0;
            }
            Field entityField = findField(chain.getClass(), "entity");
            if (entityField == null) {
                return 0;
            }
            entityField.setAccessible(true);
            Object entityObj = entityField.get(chain);
            if (shouldClearEntity(entityObj, unloaded, activeLevel, clearAll)) {
                tailField.set(model, null);
                return 1;
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    private static int clearMowzieRendererFields(Object renderer, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        int cleared = 0;
        cleared += clearEntityFieldByName(renderer, "entity", "source", unloaded, activeLevel, clearAll);
        cleared += clearEntityFieldByName(renderer, "entity", "multiBufferSource", unloaded, activeLevel, clearAll);
        Object layersContainer = getDeclaredFieldValue(renderer, "renderLayers");
        if (layersContainer != null) {
            Object layersObj = getDeclaredFieldValue(layersContainer, "layers");
            if (layersObj instanceof Iterable<?> layers) {
                for (Object layer : layers) {
                    if (layer != null && GECKO_ITEM_LAYER.equals(layer.getClass().getName())) {
                        cleared += clearEntityFieldByName(layer, "entity", null, unloaded, activeLevel, clearAll);
                    }
                }
            }
        }
        return cleared;
    }

    private static int clearBomdGeoRenderer(Object renderer, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        int cleared = 0;
        cleared += inspectBomdDelegate(getDeclaredFieldValue(renderer, "renderer"), unloaded, activeLevel, clearAll);
        cleared += inspectBomdDelegate(getDeclaredFieldValue(renderer, "renderWithModel"), unloaded, activeLevel, clearAll);
        cleared += inspectBomdDelegate(getDeclaredFieldValue(renderer, "overlayOverride"), unloaded, activeLevel, clearAll);
        cleared += inspectBomdDelegate(getDeclaredFieldValue(renderer, "iBoneLight"), unloaded, activeLevel, clearAll);
        return cleared;
    }

    private static int inspectBomdDelegate(Object delegate, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        if (delegate == null) {
            return 0;
        }
        String cls = delegate.getClass().getName();
        if (cls.startsWith(BOMD_PACKAGE_PREFIX)) {
            int cleared = 0;
            cleared += clearEntityFieldByName(delegate, "gauntletEntity", "geoModelProvider", unloaded, activeLevel, clearAll);
            cleared += clearEntityFieldByName(delegate, "obsidilithEntity", null, unloaded, activeLevel, clearAll);
            cleared += clearEntityFieldByName(delegate, "entity", null, unloaded, activeLevel, clearAll);
            if (cleared > 0) {
                return cleared;
            }
        }
        Object listObj = getDeclaredFieldValue(delegate, "rendererList");
        if (listObj instanceof Iterable<?> iterable) {
            int cleared = 0;
            for (Object item : iterable) {
                if (item != null && item != delegate) {
                    cleared += inspectBomdDelegate(item, unloaded, activeLevel, clearAll);
                }
            }
            return cleared;
        }
        return 0;
    }

    private static int clearEntityFieldByName(Object target, String entityFieldName, String companionFieldName,
                                              ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        try {
            Field entityField = findField(target.getClass(), entityFieldName);
            if (entityField == null) {
                return 0;
            }
            entityField.setAccessible(true);
            Object entityObj = entityField.get(target);
            boolean clear = clearAll || shouldClearEntity(entityObj, unloaded, activeLevel, false);
            Field companionField = companionFieldName != null ? findField(target.getClass(), companionFieldName) : null;
            if (!clear && companionField != null && entityObj == null) {
                companionField.setAccessible(true);
                if (companionField.get(target) != null) {
                    clear = true;
                }
            }
            if (!clear) {
                return 0;
            }
            boolean changed = false;
            if (entityObj != null) {
                entityField.set(target, null);
                changed = true;
            }
            if (companionField != null) {
                companionField.setAccessible(true);
                if (companionField.get(target) != null) {
                    companionField.set(target, null);
                    changed = true;
                }
            }
            return changed ? 1 : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static synchronized void resolveLootBeams() {
        if (lootBeamsResolved || lootBeamsDisabled) {
            return;
        }
        try {
            Class<?> cacheCls = Class.forName(LOOTBEAMS_CACHE_CLASS);
            lootBeamsCacheField = cacheCls.getDeclaredField("cache");
            lootBeamsCacheField.setAccessible(true);
            guavaInvalidateAllMethod = Class.forName("com.google.common.cache.Cache").getMethod("invalidateAll");
            lootBeamsResolved = true;
        } catch (Throwable t) {
            lootBeamsDisabled = true;
            LOGGER.warn("[PEAK Fixes] Skipping Loot Beams LBItemEntityCache cleanup: {}", t.toString());
        }
    }

    private static int clearLootBeamsCache() {
        if (lootBeamsDisabled) {
            return 0;
        }
        if (!lootBeamsResolved) {
            resolveLootBeams();
            if (lootBeamsDisabled) {
                return 0;
            }
        }
        try {
            Object cache = lootBeamsCacheField.get(null);
            if (cache != null) {
                guavaInvalidateAllMethod.invoke(cache);
                return 1;
            }
        } catch (Throwable t) {
            lootBeamsDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Loot Beams LBItemEntityCache cleanup: {}", t.toString());
        }
        return 0;
    }

    private static boolean shouldClearEntity(Object entityObj, ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        if (clearAll) {
            return entityObj != null;
        }
        if (!(entityObj instanceof Entity entity)) {
            return false;
        }
        if (unloaded != null) {
            return entity.level() == unloaded;
        }
        return entity.level() instanceof ClientLevel cl && cl != activeLevel;
    }

    private static Object getDeclaredFieldValue(Object target, String name) {
        try {
            Field f = findField(target.getClass(), name);
            if (f == null) {
                return null;
            }
            f.setAccessible(true);
            return f.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            try {
                return cur.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }
}
