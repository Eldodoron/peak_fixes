package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;

/**
 * Releases stale player and {@code ItemEntity} references held by Leaky's
 * {@code ItemUpdateMixin.closePlayer} field and per-level {@code ItemClusterManager}
 * when players change dimensions, log out, or a {@code ServerLevel} unloads.
 */
public final class LeakyItemLeakCleaner {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;

    private static Field closePlayerField;
    private static Class<?> serverLevelClusterManagerClass;
    private static Method getClusterManagerMethod;
    private static Field clusterSpatialStorageField;
    private static Field clusterStorageField;
    private static Field toRemoveField;

    private LeakyItemLeakCleaner() {}

    public static void register() {
        if (!ModList.get().isLoaded("leaky") || !PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_LEAKY_CLEAR_STALE_ITEM_REFS)) {
            return;
        }
        NeoForge.EVENT_BUS.register(LeakyItemLeakCleaner.class);
        LOGGER.info("[PEAK Fixes] Registered Leaky stale item reference cleaner.");
    }

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            closePlayerField = ItemEntity.class.getDeclaredField("closePlayer");
            closePlayerField.setAccessible(true);

            serverLevelClusterManagerClass = Class.forName("com.leaky.storage.ServerLevelClusterManager");
            getClusterManagerMethod = serverLevelClusterManagerClass.getMethod("leaky$getItemClusterManager");

            Class<?> managerClass = Class.forName("com.leaky.storage.ItemClusterManager");
            clusterSpatialStorageField = managerClass.getDeclaredField("clusterSpatialStorage");
            clusterSpatialStorageField.setAccessible(true);
            clusterStorageField = managerClass.getDeclaredField("clusterStorage");
            clusterStorageField.setAccessible(true);
            toRemoveField = managerClass.getDeclaredField("toRemove");
            toRemoveField.setAccessible(true);

            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Leaky stale item reference cleaner (reflection failed): {}", t.toString());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (disabled) {
            return;
        }
        Player player = event.getEntity();
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ServerLevel fromLevel = server.getLevel(event.getFrom());
        if (fromLevel != null) {
            clearClosePlayerRefs(fromLevel, player);
        }
        ServerLevel toLevel = server.getLevel(event.getTo());
        if (toLevel != null) {
            rebindNearbyItems(toLevel, player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (disabled) {
            return;
        }
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel serverLevel) {
            rebindNearbyItems(serverLevel, player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (disabled) {
            return;
        }
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel serverLevel) {
            clearClosePlayerRefs(serverLevel, player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerLevelUnload(LevelEvent.Unload event) {
        if (disabled || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            if (!serverLevelClusterManagerClass.isInstance(serverLevel)) {
                return;
            }
            Object manager = getClusterManagerMethod.invoke(serverLevel);
            if (manager == null) {
                return;
            }
            int cleared = 0;
            Object spatialObj = clusterSpatialStorageField.get(manager);
            if (spatialObj instanceof Map<?, ?> spatial && !spatial.isEmpty()) {
                cleared += spatial.size();
                spatial.clear();
            }
            Object storageObj = clusterStorageField.get(manager);
            if (storageObj instanceof Collection<?> storage && !storage.isEmpty()) {
                cleared += storage.size();
                storage.clear();
            }
            Object removeObj = toRemoveField.get(manager);
            if (removeObj instanceof Collection<?> toRemove && !toRemove.isEmpty()) {
                toRemove.clear();
            }
            if (cleared > 0) {
                LOGGER.info("[PEAK Fixes] Cleared {} Leaky item cluster entry(ies) on level unload.", cleared);
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Leaky stale item reference cleaner (level unload failed): {}", t.toString());
        }
    }

    private static void clearClosePlayerRefs(ServerLevel level, Player departedPlayer) {
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            int cleared = 0;
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof ItemEntity item)) {
                    continue;
                }
                Object ref = closePlayerField.get(item);
                if (ref == null) {
                    continue;
                }
                if (ref == departedPlayer || (ref instanceof Player p && (p.isRemoved() || p.level() != level))) {
                    Player replacement = findNearestOtherPlayer(level, item, departedPlayer);
                    closePlayerField.set(item, replacement);
                    cleared++;
                }
            }
            if (cleared > 0) {
                LOGGER.info("[PEAK Fixes] Cleared/reassigned {} stale Leaky closePlayer reference(s) from unloaded/departed level {}.",
                        cleared, level.dimension().location());
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Leaky stale item reference cleaner (closePlayer sweep failed): {}", t.toString());
        }
    }

    private static Player findNearestOtherPlayer(ServerLevel level, ItemEntity item, Player departedPlayer) {
        Player nearest = null;
        double bestDistSqr = 1024.0D;
        for (Player candidate : level.players()) {
            if (candidate == departedPlayer || candidate.isRemoved() || candidate.level() != level) {
                continue;
            }
            double d2 = candidate.distanceToSqr(item);
            if (d2 <= bestDistSqr) {
                bestDistSqr = d2;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private static void rebindNearbyItems(ServerLevel level, Player arrivingPlayer) {
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, arrivingPlayer.getBoundingBox().inflate(32.0D))) {
                if (closePlayerField.get(item) == null) {
                    closePlayerField.set(item, arrivingPlayer);
                }
            }
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Leaky stale item reference cleaner (rebind failed): {}", t.toString());
        }
    }
}
