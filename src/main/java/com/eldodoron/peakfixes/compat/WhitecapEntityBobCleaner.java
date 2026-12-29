package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Clears Whitecap's {@code EntityBob.INSTANCE.ramps} map on dimension unload and logout so
 * bobbing ramp entries from the previous world are released immediately.
 */
public final class WhitecapEntityBobCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;
    private static Field instanceField;
    private static Field rampsField;

    private WhitecapEntityBobCleaner() {}

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> entityBobCls = Class.forName("dev.fallingcloud.whitecap.physics.EntityBob");
            instanceField = entityBobCls.getField("INSTANCE");
            rampsField = entityBobCls.getDeclaredField("ramps");
            rampsField.setAccessible(true);
            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Whitecap EntityBob ramp cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearRamps() {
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
            Object instance = instanceField.get(null);
            if (instance == null) {
                return;
            }
            Object rampsObj = rampsField.get(instance);
            if (rampsObj instanceof Map<?, ?> ramps && !ramps.isEmpty()) {
                int removed = ramps.size();
                ramps.clear();
                LOGGER.info("[PEAK Fixes] Cleared {} Whitecap EntityBob ramp entry(ies).", removed);
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Whitecap EntityBob ramp cleanup (clear failed): {}", t.toString());
        }
    }
}
