package com.eldodoron.peakfixes.compat;

import com.faboslav.structurify.common.Structurify;
import com.faboslav.structurify.common.config.StructurifyConfig;
import com.faboslav.structurify.common.config.data.StructureData;
import com.faboslav.structurify.common.config.data.structure.DistanceFromWorldCenterCheckData;
import com.faboslav.structurify.common.world.level.structure.StructurePlacementResolver;
import com.faboslav.structurify.common.world.level.structure.checks.StructureDistanceFromWorldCenterCheck;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.loading.LoadingModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Optional bridge to Structurify runtime structure checks so Meridian's
 * distant structure placement and generation match active pack rules.
 */
public final class MeridianStructurifyCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final boolean STRUCTURIFY_LOADED = isModPresent("structurify");
    private static final AtomicBoolean LOGGED_ERROR = new AtomicBoolean(false);

    private MeridianStructurifyCompat() {}

    private static boolean isModPresent(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    public static boolean pushOriginalPlacementChunksOnly() {
        if (!STRUCTURIFY_LOADED) {
            return false;
        }
        try {
            return Bridge.pushOriginalPlacementChunksOnly();
        } catch (Throwable t) {
            logOnce("Failed to enable Structurify original-placement mode", t);
            return false;
        }
    }

    public static void popOriginalPlacementChunksOnly(boolean prev) {
        if (!STRUCTURIFY_LOADED) {
            return;
        }
        try {
            Bridge.popOriginalPlacementChunksOnly(prev);
        } catch (Throwable t) {
            logOnce("Failed to restore Structurify original-placement mode", t);
        }
    }

    public static boolean isStructureAllowed(String structureId, int chunkX, int chunkZ) {
        if (!STRUCTURIFY_LOADED || structureId == null || structureId.isEmpty()) {
            return true;
        }
        try {
            return Bridge.isStructureAllowed(structureId, chunkX, chunkZ);
        } catch (Throwable t) {
            logOnce("Failed to evaluate Structurify structure filter", t);
            return true;
        }
    }

    private static void logOnce(String context, Throwable t) {
        if (LOGGED_ERROR.compareAndSet(false, true)) {
            LOGGER.warn("[PEAK Fixes] {}: {}", context, t.toString());
        }
    }

    private static final class Bridge {
        private Bridge() {}

        static boolean pushOriginalPlacementChunksOnly() {
            boolean prev = StructurePlacementResolver.shouldUseOriginalPlacementChunksOnly();
            StructurePlacementResolver.setUseOriginalPlacementChunksOnly(true);
            return prev;
        }

        static void popOriginalPlacementChunksOnly(boolean prev) {
            StructurePlacementResolver.setUseOriginalPlacementChunksOnly(prev);
        }

        static boolean isStructureAllowed(String structureId, int chunkX, int chunkZ) {
            StructurifyConfig config = Structurify.getConfig();
            if (config == null || !config.isLoaded) {
                return true;
            }
            if (config.disableAllStructures) {
                return false;
            }
            ResourceLocation id = ResourceLocation.tryParse(structureId);
            if (id == null) {
                return true;
            }
            StructureData data = config.getStructureData().getOrDefault(structureId, null);
            if (data == null) {
                return true;
            }
            if (data.isDisabled()) {
                return false;
            }
            DistanceFromWorldCenterCheckData distData =
                    StructureDistanceFromWorldCenterCheck.getDistanceFromWorldCenterData(id, data);
            if (distData != null
                    && !StructureDistanceFromWorldCenterCheck.checkDistanceFromWorldCenter(distData, new ChunkPos(chunkX, chunkZ))) {
                return false;
            }
            return true;
        }
    }
}
