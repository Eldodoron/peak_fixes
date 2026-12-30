package com.eldodoron.peakfixes.compat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reflection bridge to Alex's Caves' Voronoi biome rarity grid so structure
 * placement mixins can skip expensive 3D BiomeSource.getBiomesWithin scans
 * when no Alex's Caves biome exists anywhere within the search radius.
 */
public final class AlexsCavesStructureCheck {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final int GRID_STEP = 8;
    private static final AtomicBoolean INIT_ATTEMPTED = new AtomicBoolean(false);
    private static final AtomicBoolean LOGGED_ERROR = new AtomicBoolean(false);

    private static volatile boolean available = false;
    private static Method getACBiomeForPosition;
    private static Method isSeedInitialized;
    private static Method getWorldSeed;
    private static Object abyssalChasmKey;

    private static final ThreadLocal<Context> CONTEXT = new ThreadLocal<>();

    public static final class Context {
        public long seed;
        public Object biomeSource;
        public int expectedRadius;
        public boolean abyssalOnly;
        public boolean active;
    }

    private AlexsCavesStructureCheck() {}

    private static void ensureInit() {
        if (INIT_ATTEMPTED.get()) {
            return;
        }
        if (!INIT_ATTEMPTED.compareAndSet(false, true)) {
            return;
        }
        try {
            Class<?> rarityCls = Class.forName("com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity");
            Class<?> seedCls = Class.forName("com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder");
            Class<?> regCls = Class.forName("com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry");

            getACBiomeForPosition = rarityCls.getMethod("getACBiomeForPosition", long.class, int.class, int.class);
            isSeedInitialized = seedCls.getMethod("isInitialized");
            getWorldSeed = seedCls.getMethod("getSeed");
            Field abyssalField = regCls.getField("ABYSSAL_CHASM");
            abyssalChasmKey = abyssalField.get(null);
            available = true;
        } catch (Throwable t) {
            available = false;
            logOnce("Failed to initialize Alex's Caves structure biome bridge", t);
        }
    }

    public static void enter(long seed, Object biomeSource, int expectedRadius, boolean abyssalOnly) {
        Context ctx = CONTEXT.get();
        if (ctx == null) {
            ctx = new Context();
            CONTEXT.set(ctx);
        }
        ctx.seed = seed;
        ctx.biomeSource = biomeSource;
        ctx.expectedRadius = expectedRadius;
        ctx.abyssalOnly = abyssalOnly;
        ctx.active = true;
    }

    public static void exit() {
        Context ctx = CONTEXT.get();
        if (ctx == null) {
            return;
        }
        ctx.active = false;
        ctx.biomeSource = null;
    }

    public static Context consumeIfMatching(Object biomeSource, int radius) {
        Context ctx = CONTEXT.get();
        if (ctx == null || !ctx.active || ctx.expectedRadius != radius || ctx.biomeSource != biomeSource) {
            return null;
        }
        ctx.active = false;
        ctx.biomeSource = null;
        return ctx;
    }

    public static boolean hasNearbyAlexsCavesBiome(long seed, int centerX, int centerZ, int radius, boolean abyssalOnly) {
        ensureInit();
        if (!available) {
            return true;
        }
        try {
            long effectiveSeed = seed;
            if (effectiveSeed == 0L) {
                Boolean init = (Boolean) isSeedInitialized.invoke(null);
                if (Boolean.TRUE.equals(init)) {
                    effectiveSeed = (Long) getWorldSeed.invoke(null);
                }
            }
            if (effectiveSeed == 0L) {
                return true;
            }
            for (int dx = -radius; ; ) {
                for (int dz = -radius; ; ) {
                    Object key = getACBiomeForPosition.invoke(null, effectiveSeed, centerX + dx, centerZ + dz);
                    if (key != null) {
                        if (!abyssalOnly || key.equals(abyssalChasmKey)) {
                            return true;
                        }
                    }
                    if (dz >= radius) {
                        break;
                    }
                    int nextZ = dz + GRID_STEP;
                    dz = nextZ > radius ? radius : nextZ;
                }
                if (dx >= radius) {
                    break;
                }
                int nextX = dx + GRID_STEP;
                dx = nextX > radius ? radius : nextX;
            }
            return false;
        } catch (Throwable t) {
            logOnce("Alex's Caves biome proximity check failed; falling back", t);
            return true;
        }
    }

    private static void logOnce(String msg, Throwable t) {
        if (LOGGED_ERROR.compareAndSet(false, true)) {
            LOGGER.warn("[PEAK Fixes] {}: {}", msg, t.toString());
        }
    }
}
