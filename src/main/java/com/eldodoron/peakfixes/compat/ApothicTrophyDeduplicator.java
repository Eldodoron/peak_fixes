package com.eldodoron.peakfixes.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelReader;

import java.util.HashSet;
import java.util.Set;

/**
 * Tracks seen Twilight Forest boss trophy keys during a single enchanting table
 * stat scan so floor and wall variants of the same boss only contribute once.
 */
public final class ApothicTrophyDeduplicator {
    private static final String TWILIGHT_NAMESPACE = "twilightforest";
    private static final String WALL_TROPHY_SUFFIX = "_wall_trophy";
    private static final String TROPHY_SUFFIX = "_trophy";

    private static final ThreadLocal<Set<String>> SEEN_TROPHIES = ThreadLocal.withInitial(HashSet::new);

    private ApothicTrophyDeduplicator() {}

    public static void reset() {
        SEEN_TROPHIES.get().clear();
    }

    public static boolean allowBlock(LevelReader level, BlockPos pos) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        if (id == null || !TWILIGHT_NAMESPACE.equals(id.getNamespace())) {
            return true;
        }
        String path = id.getPath();
        String bossKey;
        if (path.endsWith(WALL_TROPHY_SUFFIX)) {
            bossKey = path.substring(0, path.length() - WALL_TROPHY_SUFFIX.length());
        } else if (path.endsWith(TROPHY_SUFFIX)) {
            bossKey = path.substring(0, path.length() - TROPHY_SUFFIX.length());
        } else {
            return true;
        }
        return SEEN_TROPHIES.get().add(bossKey);
    }
}
