package com.eldodoron.peakfixes.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Map;

/**
 * Releases stale client references retained across dimension changes and disconnect by
 * Touch'n Motion ({@code EntityStates}), Perception ({@code ShakeManager.SHAKES}), and
 * EMF Compat: Core ({@code SubLevelHeight.RIDES}).
 */
public final class RemainingClientLeakCleaners {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    // Touch'n Motion
    private static volatile boolean tnmResolved = false;
    private static volatile boolean tnmDisabled = false;
    private static Method tnmClearAllMethod;

    // Perception
    private static volatile boolean perceptionResolved = false;
    private static volatile boolean perceptionDisabled = false;
    private static Field perceptionShakesField;
    private static Field perceptionShakeSourceField;
    private static Class<?> perceptionEntityShakeSourceClass;
    private static Method perceptionGetSourceMethod;

    // EMF Compat: Core
    private static volatile boolean emfResolved = false;
    private static volatile boolean emfDisabled = false;
    private static Field emfRidesField;
    private static Field emfRideLevelField;

    private RemainingClientLeakCleaners() {}

    private static synchronized void resolveTnm() {
        if (tnmResolved || tnmDisabled) {
            return;
        }
        try {
            Class<?> entityStatesClass = Class.forName("strm.touchnmotion.interaction.EntityStates");
            tnmClearAllMethod = entityStatesClass.getMethod("clearAll");
            tnmResolved = true;
        } catch (Throwable t) {
            tnmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Touch'n Motion EntityStates leak cleanup (reflection failed): {}", t.toString());
        }
    }

    public static void clearTouchNMotionStates() {
        if (tnmDisabled) {
            return;
        }
        if (!tnmResolved) {
            resolveTnm();
            if (tnmDisabled) {
                return;
            }
        }
        try {
            tnmClearAllMethod.invoke(null);
        } catch (Throwable t) {
            tnmDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Touch'n Motion EntityStates leak cleanup (invocation failed): {}", t.toString());
        }
    }

    private static synchronized void resolvePerception() {
        if (perceptionResolved || perceptionDisabled) {
            return;
        }
        try {
            Class<?> managerClass = Class.forName("it.hurts.octostudios.perception.common.modules.shake.ShakeManager");
            perceptionShakesField = managerClass.getField("SHAKES");

            Class<?> shakeClass = Class.forName("it.hurts.octostudios.perception.common.modules.shake.Shake");
            perceptionShakeSourceField = shakeClass.getDeclaredField("source");
            perceptionShakeSourceField.setAccessible(true);

            perceptionEntityShakeSourceClass =
                    Class.forName("it.hurts.octostudios.perception.common.modules.shake.data.EntityShakeSource");
            perceptionGetSourceMethod = perceptionEntityShakeSourceClass.getMethod("getSource");

            perceptionResolved = true;
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearPerceptionShakesForLevel(ClientLevel unloaded) {
        if (perceptionDisabled || unloaded == null) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes == null || shakes.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = shakes.entrySet().iterator();
            while (it.hasNext()) {
                Object shake = it.next().getValue();
                Entity entity = extractShakeEntity(shake);
                if (entity != null && entity.level() == unloaded) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale Perception shake reference(s) on level unload.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearPerceptionShakesForPlayer(Entity oldPlayer) {
        if (perceptionDisabled || oldPlayer == null) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes == null || shakes.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = shakes.entrySet().iterator();
            while (it.hasNext()) {
                Object shake = it.next().getValue();
                if (extractShakeEntity(shake) == oldPlayer) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale Perception shake reference(s) on player clone.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (clone purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearAllPerceptionShakes() {
        if (perceptionDisabled) {
            return;
        }
        if (!perceptionResolved) {
            resolvePerception();
            if (perceptionDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> shakes = (Map<Object, Object>) perceptionShakesField.get(null);
            if (shakes != null && !shakes.isEmpty()) {
                int removed = shakes.size();
                shakes.clear();
                LOGGER.info("[PEAK Fixes] Cleared {} Perception shake reference(s) on logout.", removed);
            }
        } catch (Throwable t) {
            perceptionDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Perception ShakeManager leak cleanup (logout purge failed): {}", t.toString());
        }
    }

    private static Entity extractShakeEntity(Object shake) throws Exception {
        if (shake == null) {
            return null;
        }
        Object source = perceptionShakeSourceField.get(shake);
        if (source == null || !perceptionEntityShakeSourceClass.isInstance(source)) {
            return null;
        }
        Object entity = perceptionGetSourceMethod.invoke(source);
        return (entity instanceof Entity e) ? e : null;
    }

    private static synchronized void resolveEmf() {
        if (emfResolved || emfDisabled) {
            return;
        }
        try {
            Class<?> subLevelHeightClass = Class.forName("strm.emfcompat.core.SubLevelHeight");
            emfRidesField = subLevelHeightClass.getDeclaredField("RIDES");
            emfRidesField.setAccessible(true);

            Class<?> rideClass = Class.forName("strm.emfcompat.core.SubLevelHeight$Ride");
            emfRideLevelField = rideClass.getDeclaredField("level");
            emfRideLevelField.setAccessible(true);

            emfResolved = true;
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearEmfRidesForLevel(ClientLevel unloaded) {
        if (emfDisabled || unloaded == null) {
            return;
        }
        if (!emfResolved) {
            resolveEmf();
            if (emfDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> rides = (Map<Object, Object>) emfRidesField.get(null);
            if (rides == null || rides.isEmpty()) {
                return;
            }
            int removed = 0;
            Iterator<Map.Entry<Object, Object>> it = rides.entrySet().iterator();
            while (it.hasNext()) {
                Object ride = it.next().getValue();
                if (ride != null && emfRideLevelField.get(ride) == unloaded) {
                    it.remove();
                    removed++;
                }
            }
            if (removed > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} stale EMF Compat SubLevelHeight entry(s) on level unload.", removed);
            }
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (unload purge failed): {}", t.toString());
        }
    }

    @SuppressWarnings("unchecked")
    public static void clearAllEmfRides() {
        if (emfDisabled) {
            return;
        }
        if (!emfResolved) {
            resolveEmf();
            if (emfDisabled) {
                return;
            }
        }
        try {
            Map<Object, Object> rides = (Map<Object, Object>) emfRidesField.get(null);
            if (rides != null && !rides.isEmpty()) {
                int removed = rides.size();
                rides.clear();
                LOGGER.info("[PEAK Fixes] Cleared {} EMF Compat SubLevelHeight entry(s) on logout.", removed);
            }
        } catch (Throwable t) {
            emfDisabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling EMF Compat SubLevelHeight leak cleanup (logout purge failed): {}", t.toString());
        }
    }
}
