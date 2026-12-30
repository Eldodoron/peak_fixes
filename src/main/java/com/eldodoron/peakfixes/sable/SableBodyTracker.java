package com.eldodoron.peakfixes.sable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks standalone Rapier rope and box handles per native scene so empty-dimension
 * physics skipping never pauses a dimension containing active non-sublevel bodies.
 */
public final class SableBodyTracker {
    private static final ConcurrentHashMap<Long, Set<Long>> ROPES_BY_SCENE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Set<Integer>> BOXES_BY_SCENE = new ConcurrentHashMap<>();

    private SableBodyTracker() {}

    public static void addRope(long sceneHandle, long ropeHandle) {
        ROPES_BY_SCENE.compute(sceneHandle, (k, set) -> {
            if (set == null) {
                set = ConcurrentHashMap.newKeySet();
            }
            set.add(ropeHandle);
            return set;
        });
    }

    public static void removeRope(long sceneHandle, long ropeHandle) {
        ROPES_BY_SCENE.computeIfPresent(sceneHandle, (k, set) -> {
            set.remove(ropeHandle);
            return set.isEmpty() ? null : set;
        });
    }

    public static void addBox(long sceneHandle, int boxId) {
        BOXES_BY_SCENE.compute(sceneHandle, (k, set) -> {
            if (set == null) {
                set = ConcurrentHashMap.newKeySet();
            }
            set.add(boxId);
            return set;
        });
    }

    public static void removeBox(long sceneHandle, int boxId) {
        BOXES_BY_SCENE.computeIfPresent(sceneHandle, (k, set) -> {
            set.remove(boxId);
            return set.isEmpty() ? null : set;
        });
    }

    public static void disposeScene(long sceneHandle) {
        ROPES_BY_SCENE.remove(sceneHandle);
        BOXES_BY_SCENE.remove(sceneHandle);
    }

    public static boolean hasExtraBodies(long sceneHandle) {
        Set<Long> ropes = ROPES_BY_SCENE.get(sceneHandle);
        if (ropes != null && !ropes.isEmpty()) {
            return true;
        }
        Set<Integer> boxes = BOXES_BY_SCENE.get(sceneHandle);
        return boxes != null && !boxes.isEmpty();
    }
}
