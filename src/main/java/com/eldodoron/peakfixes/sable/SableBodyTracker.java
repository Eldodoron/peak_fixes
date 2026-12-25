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
        ROPES_BY_SCENE.computeIfAbsent(sceneHandle, k -> ConcurrentHashMap.newKeySet()).add(ropeHandle);
    }

    public static void removeRope(long sceneHandle, long ropeHandle) {
        Set<Long> set = ROPES_BY_SCENE.get(sceneHandle);
        if (set != null) {
            set.remove(ropeHandle);
            if (set.isEmpty()) {
                ROPES_BY_SCENE.remove(sceneHandle, set);
            }
        }
    }

    public static void addBox(long sceneHandle, int boxId) {
        BOXES_BY_SCENE.computeIfAbsent(sceneHandle, k -> ConcurrentHashMap.newKeySet()).add(boxId);
    }

    public static void removeBox(long sceneHandle, int boxId) {
        Set<Integer> set = BOXES_BY_SCENE.get(sceneHandle);
        if (set != null) {
            set.remove(boxId);
            if (set.isEmpty()) {
                BOXES_BY_SCENE.remove(sceneHandle, set);
            }
        }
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
