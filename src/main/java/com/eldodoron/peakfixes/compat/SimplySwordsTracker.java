package com.eldodoron.peakfixes.compat;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.sweenus.simplyswords.entity.SimplySwordsBeeEntity;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks active {@link SimplySwordsBeeEntity} counts per {@link ServerLevel}
 * so {@code HivemindSwarmManager.hasActive(ServerLevel)} avoids scanning
 * every entity in the dimension each tick when no bees exist.
 */
public final class SimplySwordsTracker {
    private static final ConcurrentHashMap<ResourceKey<Level>, AtomicInteger> BEE_COUNTS = new ConcurrentHashMap<>();

    private SimplySwordsTracker() {}

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof SimplySwordsBeeEntity) {
            BEE_COUNTS.computeIfAbsent(event.getLevel().dimension(), k -> new AtomicInteger(0)).incrementAndGet();
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof SimplySwordsBeeEntity) {
            AtomicInteger count = BEE_COUNTS.get(event.getLevel().dimension());
            if (count != null) {
                count.updateAndGet(v -> Math.max(0, v - 1));
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            BEE_COUNTS.remove(serverLevel.dimension());
        }
    }

    public static boolean hasAnyBees(ServerLevel level) {
        AtomicInteger count = BEE_COUNTS.get(level.dimension());
        return count != null && count.get() > 0;
    }
}
