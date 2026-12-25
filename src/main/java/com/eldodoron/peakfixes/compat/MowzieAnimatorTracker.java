package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tracks Mowzie's Mobs {@code MMModelAnimator} instances stored on singleton entity renderers
 * so their last-animated entity reference is cleared when that entity's {@code ClientLevel} unloads.
 */
public final class MowzieAnimatorTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final Set<PeakFixesMowzieAnimator> ANIMATORS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private MowzieAnimatorTracker() {}

    public static void register(PeakFixesMowzieAnimator animator) {
        ANIMATORS.add(animator);
    }

    public static void clearForLevel(Object unloadedLevel) {
        if (unloadedLevel == null) {
            return;
        }
        List<PeakFixesMowzieAnimator> snapshot;
        synchronized (ANIMATORS) {
            snapshot = new ArrayList<>(ANIMATORS);
        }
        int cleared = 0;
        for (PeakFixesMowzieAnimator animator : snapshot) {
            if (animator != null && animator.peakFixes$clearIfLevel(unloadedLevel)) {
                cleared++;
            }
        }
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} stale Mowzie's Mobs model animator entity reference(s) on level unload.", cleared);
        }
    }

    public static void clearAll() {
        List<PeakFixesMowzieAnimator> snapshot;
        synchronized (ANIMATORS) {
            snapshot = new ArrayList<>(ANIMATORS);
        }
        int cleared = 0;
        for (PeakFixesMowzieAnimator animator : snapshot) {
            if (animator != null && animator.peakFixes$clearEntity()) {
                cleared++;
            }
        }
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} Mowzie's Mobs model animator entity reference(s) on logout.", cleared);
        }
    }
}
