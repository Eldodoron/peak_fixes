package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Reflection helper that clears Shine's ColoredLightRenderer uniform-location
 * cache after shader reloads so reused OpenGL program IDs do not retain stale
 * uniform locations (which causes GL_INVALID_OPERATION errors).
 */
public final class ShineUniformCacheCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean initialized = false;
    private static volatile boolean failed = false;
    private static Field uniformLocationsField;
    private static Field cachedProgramIdField;
    private static Field cachedLocationsField;
    private static Field cachedUploadValidField;

    private ShineUniformCacheCleaner() {}

    public static void clearOnShaderReload() {
        if (failed) {
            return;
        }
        try {
            if (!initialized) {
                Class<?> cls = Class.forName("com.bloom.client.coloredlight.ColoredLightRenderer");
                uniformLocationsField = findStaticField(cls, "UNIFORM_LOCATIONS");
                cachedProgramIdField = findStaticField(cls, "cachedUniformLocationsProgramId");
                cachedLocationsField = findStaticField(cls, "cachedUniformLocations");
                cachedUploadValidField = findStaticField(cls, "cachedUniformUploadValid");
                initialized = true;
            }
            if (uniformLocationsField != null) {
                Object mapObj = uniformLocationsField.get(null);
                if (mapObj instanceof Map<?, ?> map) {
                    map.clear();
                }
            }
            if (cachedProgramIdField != null) {
                cachedProgramIdField.setInt(null, 0);
            }
            if (cachedLocationsField != null) {
                cachedLocationsField.set(null, null);
            }
            if (cachedUploadValidField != null) {
                cachedUploadValidField.setBoolean(null, false);
            }
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("[PEAK Fixes] Failed to clear Shine uniform cache on shader reload: {}", t.toString());
        }
    }

    private static Field findStaticField(Class<?> cls, String name) throws NoSuchFieldException {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
}
