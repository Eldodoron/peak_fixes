package com.eldodoron.peakfixes.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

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

            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling DH ClientLevel leak cleanup (reflection failed): {}", t.toString());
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

            if (removedChunks > 0 || removedLevels > 0) {
                LOGGER.info("[PEAK Fixes] Cleared stale DH client references on level unload (waitingChunks={}, waitingLevels={}).",
                        removedChunks, removedLevels);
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

            if (removedChunks > 0 || removedLevels > 0) {
                LOGGER.info("[PEAK Fixes] Cleared DH client references on logout (waitingChunks={}, waitingLevels={}).",
                        removedChunks, removedLevels);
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
}
