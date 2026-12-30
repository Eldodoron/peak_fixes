package com.eldodoron.peakfixes.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Purges stale {@code ClientLevelWrapper_neoforge} entries from Distant Horizons'
 * {@code ClientApi} waiting queues when a client dimension unloads or logs out.
 */
public final class DhClientLeakCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;

    private static Object clientApiInstance;
    private static Field waitingChunkMapField;
    private static Field waitingClientLevelsField;
    private static Method clearLevelRefsMethod;
    private static Class<?> wrapperClass;
    private static Method wrapperGetLevelMethod;
    private static Method wrapperClearColorCacheMethod;
    private static Field pairFirstField;

    private static Field levelWrapperMapField;
    private static Method wrapperTryUnloadMethod;
    private static Method sharedApiGetWorldMethod;
    private static Method abstractDhWorldUnloadMethod;
    private static Field dhServerWorldLevelsField;
    private static Field dhClientWorldWrappersField;
    private static Object keyedLevelManagerObj;
    private static Field keyedLevelsCacheField;
    private static Object worldChunkUpdateManagerObj;
    private static Field updateQueueByLevelWrapperField;
    private static Method queueClearMethod;
    private static Field queuedChunkCacheField;
    private static Method cacheAsMapMethod;
    private static Field chunkWrappedLevelField;

    private static volatile boolean quadTreeResolved = false;
    private static volatile boolean quadTreeDisabled = false;
    private static Field qtTreeTickLockField;
    private static Field qtEnabledSectionLockField;
    private static Field qtEnabledSectionsField;
    private static Field qtAltEnabledSectionsField;
    private static Field qtDebugNodeListField;
    private static Field qtBeaconListField;
    private static Field qtTickNodeHolderField;
    private static Method qtTickNodeHolderClearMethod;

    private DhClientLeakCleaner() {}

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> clientApiClass = Class.forName("com.seibel.distanthorizons.core.api.internal.ClientApi");
            Field instanceField = clientApiClass.getField("INSTANCE");
            clientApiInstance = instanceField.get(null);
            waitingChunkMapField = clientApiClass.getField("waitingChunkByClientLevelAndPos");
            waitingClientLevelsField = clientApiClass.getField("waitingClientLevels");
            clearLevelRefsMethod = clientApiClass.getMethod("clearLevelReferences");

            wrapperClass = Class.forName("com.seibel.distanthorizons.common.wrappers.world.ClientLevelWrapper_neoforge");
            wrapperGetLevelMethod = wrapperClass.getMethod("getLevel");
            wrapperClearColorCacheMethod = wrapperClass.getMethod("clearBlockColorCache");

            Class<?> pairClass = Class.forName("com.seibel.distanthorizons.core.util.objects.Pair");
            pairFirstField = pairClass.getField("first");

            resolveOptionalCaches();

            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH ClientLevel leak cleanup (reflection failed): {}", t.toString());
        }
    }

    private static void resolveOptionalCaches() {
        try {
            levelWrapperMapField = wrapperClass.getDeclaredField("LEVEL_WRAPPER_REF_BY_CLIENT_LEVEL");
            levelWrapperMapField.setAccessible(true);
        } catch (Throwable ignored) {
            levelWrapperMapField = null;
        }

        try {
            wrapperTryUnloadMethod = wrapperClass.getDeclaredMethod("tryUnloadFromWorld");
            wrapperTryUnloadMethod.setAccessible(true);
        } catch (Throwable ignored) {
            wrapperTryUnloadMethod = null;
        }

        try {
            Class<?> sharedApiClass = Class.forName("com.seibel.distanthorizons.core.api.internal.SharedApi");
            sharedApiGetWorldMethod = sharedApiClass.getMethod("getAbstractDhWorld");
            Class<?> levelWrapperInterface = Class.forName("com.seibel.distanthorizons.core.wrapperInterfaces.world.ILevelWrapper");
            abstractDhWorldUnloadMethod = Class.forName("com.seibel.distanthorizons.core.world.AbstractDhWorld")
                    .getMethod("unloadLevel", levelWrapperInterface);
        } catch (Throwable ignored) {
            sharedApiGetWorldMethod = null;
            abstractDhWorldUnloadMethod = null;
        }

        try {
            dhServerWorldLevelsField = Class.forName("com.seibel.distanthorizons.core.world.AbstractDhServerWorld")
                    .getDeclaredField("dhLevelByLevelWrapper");
            dhServerWorldLevelsField.setAccessible(true);
        } catch (Throwable ignored) {
            dhServerWorldLevelsField = null;
        }

        try {
            dhClientWorldWrappersField = Class.forName("com.seibel.distanthorizons.core.world.DhClientWorld")
                    .getDeclaredField("clientLevelWrapperSetByDhId");
            dhClientWorldWrappersField.setAccessible(true);
        } catch (Throwable ignored) {
            dhClientWorldWrappersField = null;
        }

        try {
            Field keyedMgrField = wrapperClass.getDeclaredField("KEYED_CLIENT_LEVEL_MANAGER");
            keyedMgrField.setAccessible(true);
            Object mgr = keyedMgrField.get(null);
            if (mgr != null) {
                Field cacheField = mgr.getClass().getDeclaredField("keyedLevelsCache");
                cacheField.setAccessible(true);
                keyedLevelManagerObj = mgr;
                keyedLevelsCacheField = cacheField;
            }
        } catch (Throwable ignored) {
            keyedLevelManagerObj = null;
            keyedLevelsCacheField = null;
        }

        try {
            Class<?> sharedApiClass = Class.forName("com.seibel.distanthorizons.core.api.internal.SharedApi");
            Object updateMgr = sharedApiClass.getField("WORLD_CHUNK_UPDATE_MANAGER").get(null);
            if (updateMgr != null) {
                Field mapField = updateMgr.getClass().getDeclaredField("updateQueueByLevelWrapper");
                mapField.setAccessible(true);
                Class<?> queueMgrClass = Class.forName("com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager");
                Method clearM = queueMgrClass.getMethod("clear");
                Field cacheF = queueMgrClass.getField("queuedChunkWrapperByChunkPos");
                Method asMapM = Class.forName("com.google.common.cache.Cache").getMethod("asMap");
                Class<?> chunkWrapperClass = Class.forName("com.seibel.distanthorizons.common.wrappers.chunk.ChunkWrapper_neoforge");
                Field wrappedLevelF = chunkWrapperClass.getDeclaredField("wrappedLevel");
                wrappedLevelF.setAccessible(true);

                worldChunkUpdateManagerObj = updateMgr;
                updateQueueByLevelWrapperField = mapField;
                queueClearMethod = clearM;
                queuedChunkCacheField = cacheF;
                cacheAsMapMethod = asMapM;
                chunkWrappedLevelField = wrappedLevelF;
            }
        } catch (Throwable ignored) {
            worldChunkUpdateManagerObj = null;
            updateQueueByLevelWrapperField = null;
            queueClearMethod = null;
            queuedChunkCacheField = null;
            cacheAsMapMethod = null;
            chunkWrappedLevelField = null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void onClientLevelUnload(ClientLevel unloaded) {
        if (disabled || unloaded == null) {
            return;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            int removedChunks = 0;
            int removedLevels = 0;
            int unloadedWrappers = 0;
            int removedKeyed = 0;
            int removedQueues = 0;
            int removedCachedChunks = 0;

            Map<Object, Object> waitingChunks = (Map<Object, Object>) waitingChunkMapField.get(clientApiInstance);
            if (waitingChunks != null) {
                Iterator<Map.Entry<Object, Object>> it = waitingChunks.entrySet().iterator();
                while (it.hasNext()) {
                    Object key = it.next().getKey();
                    if (key == null) {
                        continue;
                    }
                    Object first = pairFirstField.get(key);
                    if (isWrapperFor(first, unloaded)) {
                        clearWrapperColors(first);
                        it.remove();
                        removedChunks++;
                    }
                }
            }

            Set<Object> waitingLevels = (Set<Object>) waitingClientLevelsField.get(clientApiInstance);
            if (waitingLevels != null) {
                synchronized (waitingLevels) {
                    Iterator<Object> it = waitingLevels.iterator();
                    while (it.hasNext()) {
                        Object wrapper = it.next();
                        if (isWrapperFor(wrapper, unloaded)) {
                            clearWrapperColors(wrapper);
                            it.remove();
                            removedLevels++;
                        }
                    }
                }
            }

            if (levelWrapperMapField != null) {
                try {
                    Map<Object, Object> wrapperMap = (Map<Object, Object>) levelWrapperMapField.get(null);
                    if (wrapperMap != null) {
                        Object ref;
                        synchronized (wrapperMap) {
                            ref = wrapperMap.get(unloaded);
                        }
                        if (ref instanceof WeakReference<?> weak) {
                            Object target = weak.get();
                            if (target != null) {
                                if (wrapperTryUnloadMethod != null) {
                                    try {
                                        wrapperTryUnloadMethod.invoke(target);
                                    } catch (Throwable ignored) {
                                    }
                                }
                                clearWrapperColors(target);
                                unloadedWrappers++;
                            }
                            synchronized (wrapperMap) {
                                if (wrapperMap.get(unloaded) == ref) {
                                    wrapperMap.remove(unloaded);
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            if (sharedApiGetWorldMethod != null && abstractDhWorldUnloadMethod != null) {
                try {
                    Object dhWorld = sharedApiGetWorldMethod.invoke(null);
                    if (dhWorld != null) {
                        if (dhServerWorldLevelsField != null && dhServerWorldLevelsField.getDeclaringClass().isInstance(dhWorld)) {
                            Map<Object, Object> levelMap = (Map<Object, Object>) dhServerWorldLevelsField.get(dhWorld);
                            if (levelMap != null && !levelMap.isEmpty()) {
                                List<Object> keys = new ArrayList<>(levelMap.keySet());
                                for (Object key : keys) {
                                    if (isWrapperFor(key, unloaded)) {
                                        try {
                                            abstractDhWorldUnloadMethod.invoke(dhWorld, key);
                                        } catch (Throwable ignored) {
                                        }
                                        clearWrapperColors(key);
                                        unloadedWrappers++;
                                    }
                                }
                            }
                        } else if (dhClientWorldWrappersField != null && dhClientWorldWrappersField.getDeclaringClass().isInstance(dhWorld)) {
                            Map<Object, Object> wrapperSets = (Map<Object, Object>) dhClientWorldWrappersField.get(dhWorld);
                            if (wrapperSets != null && !wrapperSets.isEmpty()) {
                                List<Object> toUnload = new ArrayList<>();
                                synchronized (wrapperSets) {
                                    for (Object value : wrapperSets.values()) {
                                        if (value instanceof Set<?> set) {
                                            synchronized (set) {
                                                for (Object w : set) {
                                                    if (isWrapperFor(w, unloaded)) {
                                                        toUnload.add(w);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                for (Object w : toUnload) {
                                    try {
                                        abstractDhWorldUnloadMethod.invoke(dhWorld, w);
                                    } catch (Throwable ignored) {
                                    }
                                    clearWrapperColors(w);
                                    unloadedWrappers++;
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            if (keyedLevelManagerObj != null && keyedLevelsCacheField != null) {
                try {
                    Map<Object, Object> keyedCache = (Map<Object, Object>) keyedLevelsCacheField.get(keyedLevelManagerObj);
                    if (keyedCache != null) {
                        synchronized (keyedCache) {
                            if (keyedCache.remove(unloaded) != null) {
                                removedKeyed++;
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            if (worldChunkUpdateManagerObj != null && updateQueueByLevelWrapperField != null) {
                try {
                    Map<Object, Object> queueMap = (Map<Object, Object>) updateQueueByLevelWrapperField.get(worldChunkUpdateManagerObj);
                    if (queueMap != null) {
                        Iterator<Map.Entry<Object, Object>> it = queueMap.entrySet().iterator();
                        while (it.hasNext()) {
                            Map.Entry<Object, Object> entry = it.next();
                            Object lvlWrapper = entry.getKey();
                            Object queueMgr = entry.getValue();
                            if (queueMgr == null) {
                                continue;
                            }
                            if (isWrapperFor(lvlWrapper, unloaded)) {
                                clearWrapperColors(lvlWrapper);
                                try {
                                    queueClearMethod.invoke(queueMgr);
                                } catch (Throwable ignored) {
                                }
                                try {
                                    Object cacheObj = queuedChunkCacheField.get(queueMgr);
                                    if (cacheObj != null) {
                                        Map<Object, Object> asMap = (Map<Object, Object>) cacheAsMapMethod.invoke(cacheObj);
                                        if (asMap != null) {
                                            removedCachedChunks += asMap.size();
                                            asMap.clear();
                                        }
                                    }
                                } catch (Throwable ignored) {
                                }
                                it.remove();
                                if (queueMgr instanceof AutoCloseable closeable) {
                                    try {
                                        closeable.close();
                                    } catch (Throwable ignored) {
                                    }
                                }
                                removedQueues++;
                            } else {
                                try {
                                    Object cacheObj = queuedChunkCacheField.get(queueMgr);
                                    if (cacheObj != null) {
                                        Map<Object, Object> asMap = (Map<Object, Object>) cacheAsMapMethod.invoke(cacheObj);
                                        if (asMap != null) {
                                            Iterator<Map.Entry<Object, Object>> cit = asMap.entrySet().iterator();
                                            while (cit.hasNext()) {
                                                Object chunkWrapper = cit.next().getValue();
                                                if (chunkWrapper != null && chunkWrappedLevelField.getDeclaringClass().isInstance(chunkWrapper)) {
                                                    Object wrappedLvl = chunkWrappedLevelField.get(chunkWrapper);
                                                    if (isWrapperFor(wrappedLvl, unloaded)) {
                                                        cit.remove();
                                                        removedCachedChunks++;
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            if (removedChunks > 0 || removedLevels > 0 || unloadedWrappers > 0
                    || removedKeyed > 0 || removedQueues > 0 || removedCachedChunks > 0) {
                LOGGER.info("[PEAK Fixes] Cleared stale DH client references on level unload (waitingChunks={}, waitingLevels={}, unloadedWrappers={}, keyedLevels={}, queues={}, cachedChunks={}).",
                        removedChunks, removedLevels, unloadedWrappers, removedKeyed, removedQueues, removedCachedChunks);
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH ClientLevel leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void onClientLogout() {
        if (disabled) {
            return;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            int removedChunks = 0;
            int removedLevels = 0;

            Map<Object, Object> waitingChunks = (Map<Object, Object>) waitingChunkMapField.get(clientApiInstance);
            if (waitingChunks != null) {
                removedChunks = waitingChunks.size();
                waitingChunks.clear();
            }

            Set<Object> waitingLevels = (Set<Object>) waitingClientLevelsField.get(clientApiInstance);
            if (waitingLevels != null) {
                synchronized (waitingLevels) {
                    removedLevels = waitingLevels.size();
                    waitingLevels.clear();
                }
            }

            clearLevelRefsMethod.invoke(null);

            int removedKeyed = 0;
            if (keyedLevelManagerObj != null && keyedLevelsCacheField != null) {
                try {
                    Map<Object, Object> keyedCache = (Map<Object, Object>) keyedLevelsCacheField.get(keyedLevelManagerObj);
                    if (keyedCache != null) {
                        synchronized (keyedCache) {
                            removedKeyed = keyedCache.size();
                            keyedCache.clear();
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            int removedQueues = 0;
            if (worldChunkUpdateManagerObj != null && updateQueueByLevelWrapperField != null) {
                try {
                    Map<Object, Object> queueMap = (Map<Object, Object>) updateQueueByLevelWrapperField.get(worldChunkUpdateManagerObj);
                    if (queueMap != null) {
                        Iterator<Map.Entry<Object, Object>> it = queueMap.entrySet().iterator();
                        while (it.hasNext()) {
                            Map.Entry<Object, Object> entry = it.next();
                            Object lvlWrapper = entry.getKey();
                            Object queueMgr = entry.getValue();
                            if (!wrapperClass.isInstance(lvlWrapper)) {
                                continue;
                            }
                            clearWrapperColors(lvlWrapper);
                            if (queueMgr != null) {
                                try {
                                    queueClearMethod.invoke(queueMgr);
                                } catch (Throwable ignored) {
                                }
                                try {
                                    Object cacheObj = queuedChunkCacheField.get(queueMgr);
                                    if (cacheObj != null) {
                                        Map<Object, Object> asMap = (Map<Object, Object>) cacheAsMapMethod.invoke(cacheObj);
                                        if (asMap != null) {
                                            asMap.clear();
                                        }
                                    }
                                } catch (Throwable ignored) {
                                }
                            }
                            it.remove();
                            if (queueMgr instanceof AutoCloseable closeable) {
                                try {
                                    closeable.close();
                                } catch (Throwable ignored) {
                                }
                            }
                            removedQueues++;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            if (removedChunks > 0 || removedLevels > 0 || removedKeyed > 0 || removedQueues > 0) {
                LOGGER.info("[PEAK Fixes] Cleared DH client references on logout (waitingChunks={}, waitingLevels={}, keyedLevels={}, queues={}).",
                        removedChunks, removedLevels, removedKeyed, removedQueues);
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH ClientLevel leak cleanup (logout purge failed): {}", t.toString());
        }
    }

    private static boolean isWrapperFor(Object obj, ClientLevel target) {
        if (obj == null || !wrapperClass.isInstance(obj)) {
            return false;
        }
        try {
            return wrapperGetLevelMethod.invoke(obj) == target;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void clearWrapperColors(Object wrapper) {
        try {
            wrapperClearColorCacheMethod.invoke(wrapper);
        } catch (Throwable ignored) {
        }
    }

    private static synchronized void resolveQuadTreeFields() {
        if (quadTreeResolved || quadTreeDisabled) {
            return;
        }
        try {
            Class<?> quadTreeClass = Class.forName("com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree");
            qtTreeTickLockField = quadTreeClass.getDeclaredField("treeTickLock");
            qtTreeTickLockField.setAccessible(true);
            qtEnabledSectionLockField = quadTreeClass.getDeclaredField("enabledRenderSectionLock");
            qtEnabledSectionLockField.setAccessible(true);
            qtEnabledSectionsField = quadTreeClass.getDeclaredField("enabledSections");
            qtEnabledSectionsField.setAccessible(true);
            qtAltEnabledSectionsField = quadTreeClass.getDeclaredField("altEnabledSections");
            qtAltEnabledSectionsField.setAccessible(true);
            qtDebugNodeListField = quadTreeClass.getDeclaredField("debugNodeList");
            qtDebugNodeListField.setAccessible(true);
            qtBeaconListField = quadTreeClass.getDeclaredField("beaconList");
            qtBeaconListField.setAccessible(true);
            qtTickNodeHolderField = quadTreeClass.getDeclaredField("tickNodeHolder");
            qtTickNodeHolderField.setAccessible(true);
            qtTickNodeHolderClearMethod = qtTickNodeHolderField.getType().getMethod("clear");
            quadTreeResolved = true;
        } catch (Throwable t) {
            quadTreeDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH LodQuadTree close cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearClosedQuadTree(Object quadTree) {
        if (quadTreeDisabled || quadTree == null) {
            return;
        }
        if (!quadTreeResolved) {
            resolveQuadTreeFields();
            if (quadTreeDisabled) {
                return;
            }
        }
        try {
            int cleared = 0;

            ReentrantLock enabledLock = (ReentrantLock) qtEnabledSectionLockField.get(quadTree);
            if (enabledLock != null) {
                enabledLock.lock();
                try {
                    List<?> enabled = (List<?>) qtEnabledSectionsField.get(quadTree);
                    if (enabled != null && !enabled.isEmpty()) {
                        cleared += enabled.size();
                        enabled.clear();
                    }
                    List<?> altEnabled = (List<?>) qtAltEnabledSectionsField.get(quadTree);
                    if (altEnabled != null && !altEnabled.isEmpty()) {
                        cleared += altEnabled.size();
                        altEnabled.clear();
                    }
                } finally {
                    enabledLock.unlock();
                }
            }

            ReentrantLock tickLock = (ReentrantLock) qtTreeTickLockField.get(quadTree);
            if (tickLock != null) {
                tickLock.lock();
                try {
                    List<?> debugNodes = (List<?>) qtDebugNodeListField.get(quadTree);
                    if (debugNodes != null && !debugNodes.isEmpty()) {
                        cleared += debugNodes.size();
                        debugNodes.clear();
                    }
                    Object holder = qtTickNodeHolderField.get(quadTree);
                    if (holder != null) {
                        qtTickNodeHolderClearMethod.invoke(holder);
                    }
                } finally {
                    tickLock.unlock();
                }
            }

            Object beacons = qtBeaconListField.get(quadTree);
            if (beacons instanceof List<?> beaconList) {
                synchronized (beaconList) {
                    if (!beaconList.isEmpty()) {
                        beaconList.clear();
                    }
                }
            }

            if (cleared > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} retained DH LodQuadTree render section reference(s) on close.", cleared);
            }
        } catch (Throwable t) {
            quadTreeDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH LodQuadTree close cleanup (purge failed): {}", t.toString());
        }
    }
}
