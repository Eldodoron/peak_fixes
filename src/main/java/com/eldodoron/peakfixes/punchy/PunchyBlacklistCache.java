package com.eldodoron.peakfixes.punchy;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import punchy.compat.TaczBlacklistCompat;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches Punchy blacklist matches by Item (when TACZ virtual gun keys are inactive)
 * and caches ApiRegistry.handLeftToMinecraft results per client tick using primitive keys only
 * to avoid retaining strong references to Player or Level instances.
 */
public final class PunchyBlacklistCache {
    public static final String NO_MATCH = new String("");
    private static final int MAX_ITEM_CACHE_SIZE = 4096;

    private static final ConcurrentHashMap<Item, String> ITEM_MATCH_CACHE = new ConcurrentHashMap<>();
    private static volatile Boolean taczAvailable;

    private static final int[] CACHED_TICK = new int[2];
    private static final int[] CACHED_PLAYER_ID = new int[2];
    private static final int[] CACHED_LEVEL_HASH = new int[2];
    private static final boolean[] CACHED_VALID = new boolean[2];
    private static final boolean[] CACHED_RESULT = new boolean[2];

    private PunchyBlacklistCache() {}

    public static void invalidateAll() {
        ITEM_MATCH_CACHE.clear();
        CACHED_VALID[0] = false;
        CACHED_VALID[1] = false;
    }

    public static boolean isTaczLoaded() {
        Boolean cached = taczAvailable;
        if (cached != null) {
            return cached;
        }
        boolean loaded;
        try {
            loaded = TaczBlacklistCompat.isAvailable();
        } catch (Throwable t) {
            loaded = false;
        }
        taczAvailable = loaded;
        return loaded;
    }

    public static String getCachedItemMatch(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isTaczLoaded()) {
            return null;
        }
        return ITEM_MATCH_CACHE.get(stack.getItem());
    }

    public static void putCachedItemMatch(ItemStack stack, String match) {
        if (stack == null || stack.isEmpty() || isTaczLoaded()) {
            return;
        }
        if (ITEM_MATCH_CACHE.size() >= MAX_ITEM_CACHE_SIZE) {
            ITEM_MATCH_CACHE.clear();
        }
        ITEM_MATCH_CACHE.put(stack.getItem(), match == null ? NO_MATCH : match);
    }

    public static Boolean tryGetHandLeftToMinecraft(Object player, boolean mainHand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.isPaused() || mc.player == null || mc.level == null || player != mc.player) {
            return null;
        }
        int slot = mainHand ? 0 : 1;
        if (!CACHED_VALID[slot]) {
            return null;
        }
        int tick = mc.player.tickCount;
        int playerId = mc.player.getId();
        int levelHash = System.identityHashCode(mc.level);
        if (CACHED_TICK[slot] == tick
                && CACHED_PLAYER_ID[slot] == playerId
                && CACHED_LEVEL_HASH[slot] == levelHash) {
            return CACHED_RESULT[slot];
        }
        return null;
    }

    public static void putHandLeftToMinecraft(Object player, boolean mainHand, boolean result) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.isPaused() || mc.player == null || mc.level == null || player != mc.player) {
            return;
        }
        int slot = mainHand ? 0 : 1;
        CACHED_TICK[slot] = mc.player.tickCount;
        CACHED_PLAYER_ID[slot] = mc.player.getId();
        CACHED_LEVEL_HASH[slot] = System.identityHashCode(mc.level);
        CACHED_RESULT[slot] = result;
        CACHED_VALID[slot] = true;
    }
}
