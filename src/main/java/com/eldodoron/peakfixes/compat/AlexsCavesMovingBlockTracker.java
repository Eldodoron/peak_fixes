package com.eldodoron.peakfixes.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks active Alex's Caves {@code AbstractMovingBlockEntity} instances per level
 * so collision checks can return immediately when none are loaded.
 */
public final class AlexsCavesMovingBlockTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final Map<Level, AtomicInteger> COUNTS = new ConcurrentHashMap<>();
    private static volatile Class<?> movingBlockClass;
    private static volatile boolean initialized = false;
    private static volatile boolean disabled = false;

    private AlexsCavesMovingBlockTracker() {}

    public static void register() {
        try {
            movingBlockClass = Class.forName(
                    "com.github.alexmodguy.alexscaves.server.entity.item.AbstractMovingBlockEntity");
            initialized = true;
            NeoForge.EVENT_BUS.register(AlexsCavesMovingBlockTracker.class);
            LOGGER.info("[PEAK Fixes] Registered Alex's Caves moving block tracker.");
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Alex's Caves moving block tracker: {}", t.toString());
        }
    }

    public static boolean hasMovingBlocks(Level level) {
        if (disabled || !initialized || level == null) {
            return true;
        }
        AtomicInteger counter = COUNTS.get(level);
        return counter != null && counter.get() > 0;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (movingBlockClass != null && movingBlockClass.isInstance(entity)) {
            COUNTS.computeIfAbsent(event.getLevel(), k -> new AtomicInteger()).incrementAndGet();
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        Entity entity = event.getEntity();
        if (movingBlockClass != null && movingBlockClass.isInstance(entity)) {
            AtomicInteger counter = COUNTS.get(event.getLevel());
            if (counter != null) {
                int v = counter.decrementAndGet();
                if (v < 0) {
                    counter.set(0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            COUNTS.remove(level);
        }
    }
}
