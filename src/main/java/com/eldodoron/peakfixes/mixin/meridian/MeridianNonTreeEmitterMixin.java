package com.eldodoron.peakfixes.mixin.meridian;

import com.leclowndu93150.meridian.api.terrain.SamplerTables;
import com.leclowndu93150.meridian.api.terrain.TreeSpecies;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skips Meridian's procedural fallback tree renderer when the species has no
 * leaves block or represents a non-tree ground decoration (such as Twilight
 * Forest hollow stumps and fallen logs), preventing bare vertical log poles
 * from appearing in distant terrain.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.ij", remap = false)
public abstract class MeridianNonTreeEmitterMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static final Set<String> PEAK_FIXES_LOGGED = ConcurrentHashMap.newKeySet();
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;
    @Unique
    private static volatile Field PEAK_FIXES_TILE_FIELD;
    @Unique
    private static volatile Field PEAK_FIXES_TABLES_FIELD;

    @Inject(
            method = "a(IIIIDLcom/leclowndu93150/meridian/obf/ln;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$skipNonTreeFallback(
            int idx,
            int cellX,
            int cellZ,
            int treeKind,
            double density,
            @Coerce Object light,
            CallbackInfo ci
    ) {
        if (PEAK_FIXES_FAILED) {
            return;
        }
        try {
            if (!PEAK_FIXES_INITIALIZED) {
                initReflection(this);
            }
            Object tile = PEAK_FIXES_TILE_FIELD.get(this);
            if (tile == null) {
                return;
            }
            SamplerTables tables = (SamplerTables) PEAK_FIXES_TABLES_FIELD.get(tile);
            if (tables == null) {
                return;
            }
            TreeSpecies species = tables.tree(treeKind).orElse(null);
            if (species == null) {
                return;
            }
            if (species.leaves() < 0 || isNonTreeFeature(species.kind())) {
                if (PEAK_FIXES_LOGGED.add(species.kind())) {
                    PEAK_FIXES_LOGGER.info("[PEAK Fixes] Skipped Meridian non-tree fallback pillar for '{}' (leaves={}).", species.kind(), species.leaves());
                }
                ci.cancel();
            }
        } catch (Throwable t) {
            PEAK_FIXES_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to inspect Meridian fallback tree species: {}", t.getMessage());
        }
    }

    @Unique
    private static boolean isNonTreeFeature(String kind) {
        if (kind == null) {
            return false;
        }
        String lower = kind.toLowerCase(Locale.ROOT);
        return lower.contains("hollow_stump")
                || lower.contains("fallen_hollow_log")
                || lower.contains("fallen_log")
                || lower.contains("dead_log");
    }

    @Unique
    private static synchronized void initReflection(Object self) throws ReflectiveOperationException {
        if (PEAK_FIXES_INITIALIZED || PEAK_FIXES_FAILED) {
            return;
        }
        Class<?> irClass = Class.forName("com.leclowndu93150.meridian.obf.ir", false, self.getClass().getClassLoader());
        Field tileField = null;
        for (Field f : self.getClass().getDeclaredFields()) {
            if ("a".equals(f.getName()) && f.getType() == irClass) {
                f.setAccessible(true);
                tileField = f;
                break;
            }
        }
        if (tileField == null) {
            throw new NoSuchFieldException("obf.ij tile field a:Lir;");
        }
        Field tablesField = null;
        for (Field f : irClass.getDeclaredFields()) {
            if ("a".equals(f.getName()) && f.getType() == SamplerTables.class) {
                f.setAccessible(true);
                tablesField = f;
                break;
            }
        }
        if (tablesField == null) {
            throw new NoSuchFieldException("obf.ir tables field a:LSamplerTables;");
        }
        PEAK_FIXES_TILE_FIELD = tileField;
        PEAK_FIXES_TABLES_FIELD = tablesField;
        PEAK_FIXES_INITIALIZED = true;
    }
}
