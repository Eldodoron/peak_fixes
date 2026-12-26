package com.eldodoron.peakfixes.compat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded LRU cache mapping Sophisticated Core {@code RENDER_INFO_TAG} data components
 * to deserialized {@code BackpackRenderInfo} instances to avoid per-frame deserialization.
 */
public final class SophisticatedBackpacksRenderCache {
    private static final int MAX_ENTRIES = 256;
    public static final Object NULL_KEY = new Object();

    private static final Map<Object, Object> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    private SophisticatedBackpacksRenderCache() {}

    public static synchronized Object get(Object key) {
        return CACHE.get(key);
    }

    public static synchronized void put(Object key, Object value) {
        if (key != null && value != null) {
            CACHE.put(key, value);
        }
    }

    public static synchronized void clear() {
        CACHE.clear();
    }
}
