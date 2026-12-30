package com.eldodoron.peakfixes.compat;

import com.bloom.client.config.BloomConfig;
import net.minecraft.client.Minecraft;

/**
 * Tracks Shine bloom enabled state across threads with volatile visibility and
 * triggers a chunk rebuild when bloom transitions from disabled back to enabled.
 */
public final class ShineBloomState {
    private static volatile boolean initialized = false;
    private static volatile boolean enabled = true;

    private ShineBloomState() {}

    public static boolean isEnabled() {
        if (!initialized) {
            BloomConfig.Data data = BloomConfig.get();
            enabled = (data == null || data.enabled);
            initialized = true;
        }
        return enabled;
    }

    public static void onConfigUpdated() {
        BloomConfig.Data data = BloomConfig.get();
        boolean nowEnabled = (data == null || data.enabled);
        boolean wasEnabled = enabled;
        enabled = nowEnabled;
        initialized = true;
        if (!wasEnabled && nowEnabled) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                mc.execute(() -> {
                    if (mc.levelRenderer != null) {
                        mc.levelRenderer.allChanged();
                    }
                });
            }
        }
    }
}
