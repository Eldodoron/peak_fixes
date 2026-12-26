package com.eldodoron.peakfixes.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Releases stale boss entity references cached inside singleton entity renderers,
 * Mowzie's Mobs {@code BossMusicPlayer} / {@code ClientProxy}, and Loot Beams cache on dimension
 * unload and logout:
 * <ul>
 *   <li>Cataclysm {@code Wadjet_Model.tail} (LionfishAPI {@code DynamicChain.entity})</li>
 *   <li>Mowzie's Mobs {@code ModelNaga.tail} ({@code DynamicChain.entity}), renderer/layer fields,
 *       {@code BossMusicPlayer} ({@code BOSS_MUSICS}/{@code currentMusic}), and {@code ClientProxy}
 *       ({@code referencedMob}/{@code sunblockSounds})</li>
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
    private static final String MOWZIE_BOSS_MUSIC_PLAYER = "com.bobmowzie.mowziesmobs.client.sound.BossMusicPlayer";
    private static final String MOWZIE_BOSS_MUSIC = "com.bobmowzie.mowziesmobs.client.sound.BossMusic";
    private static final String MOWZIE_BOSS_MUSIC_SOUND = "com.bobmowzie.mowziesmobs.client.sound.BossMusicSound";
    private static final String MOWZIE_COMMON = "com.bobmowzie.mowziesmobs.MMCommon";
    private static final String MOWZIE_CLIENT_PROXY = "com.bobmowzie.mowziesmobs.client.ClientProxy";
    private static final String MOWZIE_SUNBLOCK_SOUND = "com.bobmowzie.mowziesmobs.client.sound.SunblockSound";

    private static volatile boolean disabled = false;
    private static volatile boolean lootBeamsResolved = false;
    private static volatile boolean lootBeamsDisabled = false;
    private static Field lootBeamsCacheField;
    private static Method guavaInvalidateAllMethod;

    private static volatile boolean mowzieAudioResolved = false;
    private static volatile boolean mowzieAudioDisabled = false;
    private static Field bossMusicsField;
    private static Field currentMusicField;
    private static Field musicBossField;
    private static Field musicSoundField;
    private static Field musicIsPlayingField;
    private static Method musicStopMethod;
    private static Field soundBossField;
    private static Method soundDoStopMethod;
    private static Field mmCommonProxyField;
    private static Class<?> clientProxyClass;
    private static Field sunblockSoundsField;
    private static Field sunblockEntityField;
    private static Method sunblockStopMethod;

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
            cleared += clearMowzieBossMusicAndProxy(unloaded, activeLevel, clearAll);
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

    private static synchronized void resolveMowzieAudio() {
        if (mowzieAudioResolved || mowzieAudioDisabled) {
            return;
        }
        try {
            Class<?> playerCls = Class.forName(MOWZIE_BOSS_MUSIC_PLAYER);
            bossMusicsField = findField(playerCls, "BOSS_MUSICS");
            currentMusicField = findField(playerCls, "currentMusic");
            if (bossMusicsField != null) bossMusicsField.setAccessible(true);
            if (currentMusicField != null) currentMusicField.setAccessible(true);

            Class<?> musicCls = Class.forName(MOWZIE_BOSS_MUSIC);
            musicBossField = findField(musicCls, "boss");
            musicSoundField = findField(musicCls, "sound");
            musicIsPlayingField = findField(musicCls, "isPlaying");
            if (musicBossField != null) musicBossField.setAccessible(true);
            if (musicSoundField != null) musicSoundField.setAccessible(true);
            if (musicIsPlayingField != null) musicIsPlayingField.setAccessible(true);
            try {
                musicStopMethod = musicCls.getMethod("stop");
            } catch (NoSuchMethodException ignored) {}

            Class<?> musicSoundCls = Class.forName(MOWZIE_BOSS_MUSIC_SOUND);
            soundBossField = findField(musicSoundCls, "boss");
            if (soundBossField != null) soundBossField.setAccessible(true);
            try {
                soundDoStopMethod = musicSoundCls.getMethod("doStop");
            } catch (NoSuchMethodException ignored) {}

            Class<?> commonCls = Class.forName(MOWZIE_COMMON);
            mmCommonProxyField = findField(commonCls, "PROXY");
            if (mmCommonProxyField != null) mmCommonProxyField.setAccessible(true);

            clientProxyClass = Class.forName(MOWZIE_CLIENT_PROXY);
            sunblockSoundsField = findField(clientProxyClass, "sunblockSounds");
            if (sunblockSoundsField != null) sunblockSoundsField.setAccessible(true);

            Class<?> sunblockCls = Class.forName(MOWZIE_SUNBLOCK_SOUND);
            sunblockEntityField = findField(sunblockCls, "entity");
            if (sunblockEntityField != null) sunblockEntityField.setAccessible(true);
            try {
                sunblockStopMethod = findMethod(sunblockCls, "stop");
                if (sunblockStopMethod != null) sunblockStopMethod.setAccessible(true);
            } catch (Throwable ignored) {}

            mowzieAudioResolved = true;
        } catch (Throwable t) {
            mowzieAudioDisabled = true;
            LOGGER.info("[PEAK Fixes] Skipping Mowzie's Mobs audio/proxy cleanup: {}", t.toString());
        }
    }

    private static int clearMowzieBossMusicAndProxy(ClientLevel unloaded, ClientLevel activeLevel, boolean clearAll) {
        if (mowzieAudioDisabled) {
            return 0;
        }
        if (!mowzieAudioResolved) {
            resolveMowzieAudio();
            if (mowzieAudioDisabled) {
                return 0;
            }
        }
        int cleared = 0;
        try {
            Set<Object> musicSet = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            Object currentMusic = currentMusicField != null ? currentMusicField.get(null) : null;
            if (currentMusic != null) {
                musicSet.add(currentMusic);
            }
            if (bossMusicsField != null) {
                Object arr = bossMusicsField.get(null);
                if (arr instanceof Object[] musics) {
                    for (Object m : musics) {
                        if (m != null) {
                            musicSet.add(m);
                        }
                    }
                }
            }

            for (Object music : musicSet) {
                Object bossObj = musicBossField != null ? musicBossField.get(music) : null;
                Object soundObj = musicSoundField != null ? musicSoundField.get(music) : null;
                Object soundBossObj = (soundObj != null && soundBossField != null) ? soundBossField.get(soundObj) : null;
                boolean shouldClear = clearAll
                        ? (bossObj != null || soundObj != null || soundBossObj != null || music == currentMusic)
                        : (shouldClearEntity(bossObj, unloaded, activeLevel, false)
                           || shouldClearEntity(soundBossObj, unloaded, activeLevel, false));
                if (!shouldClear) {
                    continue;
                }
                boolean isPlaying = musicIsPlayingField != null && Boolean.TRUE.equals(musicIsPlayingField.get(music));
                if (isPlaying && musicStopMethod != null) {
                    try {
                        musicStopMethod.invoke(music);
                    } catch (Throwable ignored) {}
                } else if (soundObj != null && soundDoStopMethod != null) {
                    try {
                        soundDoStopMethod.invoke(soundObj);
                    } catch (Throwable ignored) {}
                }
                if (soundObj != null && soundBossField != null) {
                    soundBossField.set(soundObj, null);
                }
                if (musicSoundField != null && musicSoundField.get(music) != null) {
                    musicSoundField.set(music, null);
                }
                if (musicBossField != null && musicBossField.get(music) != null) {
                    musicBossField.set(music, null);
                }
                if (currentMusicField != null && currentMusicField.get(null) == music) {
                    currentMusicField.set(null, null);
                    currentMusic = null;
                }
                cleared++;
            }

            if (mmCommonProxyField != null && clientProxyClass != null) {
                Object proxy = mmCommonProxyField.get(null);
                if (proxy != null && clientProxyClass.isInstance(proxy)) {
                    cleared += clearEntityFieldByName(proxy, "referencedMob", null, unloaded, activeLevel, clearAll);
                }
            }

            if (sunblockSoundsField != null && sunblockEntityField != null) {
                Object soundsObj = sunblockSoundsField.get(null);
                if (soundsObj instanceof Collection<?> sounds && !sounds.isEmpty()) {
                    synchronized (sounds) {
                        Iterator<?> it = sounds.iterator();
                        while (it.hasNext()) {
                            Object s = it.next();
                            if (s == null) {
                                continue;
                            }
                            Object ent = sunblockEntityField.get(s);
                            if (clearAll || shouldClearEntity(ent, unloaded, activeLevel, false)) {
                                if (sunblockStopMethod != null) {
                                    try {
                                        sunblockStopMethod.invoke(s);
                                    } catch (Throwable ignored) {}
                                }
                                try {
                                    sunblockEntityField.set(s, null);
                                } catch (Throwable ignored) {}
                                it.remove();
                                cleared++;
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            mowzieAudioDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Mowzie's Mobs audio/proxy cleanup: {}", t.toString());
        }
        return cleared;
    }

    private static Method findMethod(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            try {
                return cur.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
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
