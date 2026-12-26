package com.eldodoron.peakfixes.compat;

import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Reflection-safe helper checking whether Punchy's first-person armor arm renderer
 * is currently active, preventing duplicate static arms from Northstar space suits.
 */
public final class NorthstarPunchyCompat {
    private static volatile boolean resolved = false;
    private static volatile boolean punchyPresent = false;
    private static Method renderArmorArmsFpMethod;
    private static Method enableModMethod;

    private NorthstarPunchyCompat() {}

    public static boolean isPunchyArmorArmsActive() {
        if (!resolved) {
            resolve();
        }
        if (!punchyPresent || renderArmorArmsFpMethod == null) {
            return false;
        }
        try {
            if (enableModMethod != null && !Boolean.TRUE.equals(enableModMethod.invoke(null))) {
                return false;
            }
            return Boolean.TRUE.equals(renderArmorArmsFpMethod.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        if (ModList.get().isLoaded("punchy")) {
            punchyPresent = true;
            try {
                Class<?> cfg = Class.forName("punchy.config.PunchyConfig");
                renderArmorArmsFpMethod = cfg.getMethod("renderArmorArmsFP");
                try {
                    enableModMethod = cfg.getMethod("enableMod");
                } catch (NoSuchMethodException ignored) {
                    try {
                        enableModMethod = cfg.getMethod("isModEnabled");
                    } catch (NoSuchMethodException ignored2) {
                        enableModMethod = null;
                    }
                }
            } catch (Throwable ignored) {
                renderArmorArmsFpMethod = null;
                enableModMethod = null;
            }
        }
        resolved = true;
    }
}
