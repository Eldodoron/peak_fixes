package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;

/**
 * Clears cached object references held by Punchy's static {@code ArmLooks.DRAW}
 * singleton so unloaded {@code LocalPlayer} and {@code ClientLevel} instances can be collected.
 */
public final class PunchyArmLooksCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;
    private static Object drawInstance;
    private static Field[] refFields;

    private PunchyArmLooksCleaner() {}

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> armLooksClass = Class.forName("punchy.client.api.ArmLooks");
            Field drawField = armLooksClass.getDeclaredField("DRAW");
            drawField.setAccessible(true);
            Object draw = drawField.get(null);
            if (draw == null) {
                disabled = true;
                return;
            }
            Class<?> drawClass = draw.getClass();
            String[] names = {"player", "poseStack", "sink", "playerModel", "armPart", "sleevePart"};
            Field[] fields = new Field[names.length];
            for (int i = 0; i < names.length; i++) {
                Field f = drawClass.getDeclaredField(names[i]);
                f.setAccessible(true);
                fields[i] = f;
            }
            drawInstance = draw;
            refFields = fields;
            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Punchy ArmLooks leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearDrawRefs() {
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
            for (Field f : refFields) {
                f.set(drawInstance, null);
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Punchy ArmLooks leak cleanup (field clear failed): {}", t.toString());
        }
    }
}
