package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Resets and refreshes Alex's Caves' static {@code ACBiomeMapHolder} and {@code ACWorldSeedHolder}
 * across server lifecycle transitions so stale {@code Holder<Biome>} instances from a previous
 * singleplayer world cannot be written into chunk packets with ID -1.
 */
public final class AlexsCavesBiomeHolderGuard {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;

    private static Method biomeMapReset;
    private static Method biomeMapSetRegistryAccess;
    private static Method biomeMapInitFromRegistry;
    private static Method seedReset;
    private static Method seedSetSeed;
    private static Method seedSetDimension;

    private AlexsCavesBiomeHolderGuard() {}

    public static void register() {
        if (!ModList.get().isLoaded("alexscaves")
                || !PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_ALEXSCAVES_BIOME_HOLDER_RESET)) {
            return;
        }
        NeoForge.EVENT_BUS.register(AlexsCavesBiomeHolderGuard.class);
        LOGGER.info("[PEAK Fixes] Registered Alex's Caves biome holder lifecycle guard.");
    }

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> biomeMapHolder = Class.forName(
                    "com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeMapHolder");
            biomeMapReset = biomeMapHolder.getMethod("reset");
            biomeMapSetRegistryAccess = biomeMapHolder.getMethod("setRegistryAccess", RegistryAccess.class);
            biomeMapInitFromRegistry = biomeMapHolder.getMethod("initializeFromRegistry", Registry.class);

            Class<?> worldSeedHolder = Class.forName(
                    "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder");
            seedReset = worldSeedHolder.getMethod("reset");
            seedSetSeed = worldSeedHolder.getMethod("setSeed", long.class);
            seedSetDimension = worldSeedHolder.getMethod("setDimension", ResourceKey.class);

            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Alex's Caves biome holder lifecycle guard (reflection failed): {}",
                    t.toString());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (disabled) {
            return;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            MinecraftServer server = event.getServer();
            RegistryAccess.Frozen registryAccess = server.registryAccess();
            Registry<Biome> biomeRegistry = registryAccess.registryOrThrow(Registries.BIOME);
            long seed = server.getWorldData().worldGenOptions().seed();

            biomeMapReset.invoke(null);
            biomeMapSetRegistryAccess.invoke(null, registryAccess);
            biomeMapInitFromRegistry.invoke(null, biomeRegistry);

            seedReset.invoke(null);
            seedSetSeed.invoke(null, seed);
            seedSetDimension.invoke(null, Level.OVERWORLD);

            LOGGER.info("[PEAK Fixes] Refreshed Alex's Caves biome and seed holders for server start (seed={}).", seed);
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Alex's Caves biome holder lifecycle guard (server start failed): {}",
                    t.toString());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerStopped(ServerStoppedEvent event) {
        if (disabled) {
            return;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return;
            }
        }
        try {
            biomeMapReset.invoke(null);
            seedReset.invoke(null);
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Alex's Caves biome holder lifecycle guard (server stop failed): {}",
                    t.toString());
        }
    }
}
