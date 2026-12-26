package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tracks Citadel {@code ModelAnimator} instances stored on singleton entity renderers
 * so their last-animated entity reference is cleared when that entity's {@code ClientLevel} unloads.
 */
public final class CitadelAnimatorTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final Set<PeakFixesCitadelAnimator> ANIMATORS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private CitadelAnimatorTracker() {}

    public static void register(PeakFixesCitadelAnimator animator) {
        ANIMATORS.add(animator);
    }

    public static void clearForLevel(Object unloadedLevel) {
        if (unloadedLevel == null) {
            return;
        }
        List<PeakFixesCitadelAnimator> snapshot = snapshot();
        int cleared = 0;
        for (PeakFixesCitadelAnimator animator : snapshot) {
            if (animator != null && animator.peakFixes$clearIfLevel(unloadedLevel)) {
                cleared++;
            }
        }
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} stale Citadel model animator entity reference(s) on level unload.", cleared);
        }
    }

    public static void sweepStaleLevels(Object activeLevel) {
        List<PeakFixesCitadelAnimator> snapshot = snapshot();
        int cleared = 0;
        for (PeakFixesCitadelAnimator animator : snapshot) {
            if (animator != null && animator.peakFixes$clearIfStaleClientLevel(activeLevel)) {
                cleared++;
            }
        }
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Swept {} stale Citadel model animator entity reference(s).", cleared);
        }
    }

    public static void clearAll() {
        List<PeakFixesCitadelAnimator> snapshot = snapshot();
        int cleared = 0;
        for (PeakFixesCitadelAnimator animator : snapshot) {
            if (animator != null && animator.peakFixes$clearEntity()) {
                cleared++;
            }
        }
        if (cleared > 0) {
            LOGGER.info("[PEAK Fixes] Cleared {} Citadel model animator entity reference(s) on logout.", cleared);
        }
    }

    private static List<PeakFixesCitadelAnimator> snapshot() {
        synchronized (ANIMATORS) {
            return new ArrayList<>(ANIMATORS);
        }
    }
}
