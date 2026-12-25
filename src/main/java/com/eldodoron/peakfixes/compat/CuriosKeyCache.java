package com.eldodoron.peakfixes.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches default {@link ItemStack} instances and Curios lookup cache keys per {@link Item}
 * so {@code CurioInventoryCapability.findCurios(Item)} and {@code findFirstCurio(Item)} do
 * not allocate stacks or stream component strings on every query.
 */
public final class CuriosKeyCache {
    private static final ConcurrentHashMap<Item, ItemStack> DEFAULT_STACKS = new ConcurrentHashMap<>(64);
    private static final ConcurrentHashMap<Item, String> CACHE_KEYS = new ConcurrentHashMap<>(64);

    private static volatile Method itemCacheKeyMethod;
    private static volatile boolean reflectionFailed = false;

    private CuriosKeyCache() {}

    public static ItemStack getCachedDefaultInstance(Item item) {
        return DEFAULT_STACKS.computeIfAbsent(item, Item::getDefaultInstance);
    }

    public static String getCachedItemKey(ItemStack stack) {
        Item item = stack.getItem();
        String cached = CACHE_KEYS.get(item);
        if (cached != null) {
            return cached;
        }

        Method method = resolveItemCacheKeyMethod();
        String key;
        if (method != null) {
            try {
                Object res = method.invoke(null, stack);
                key = res != null ? res.toString() : BuiltInRegistries.ITEM.getKey(item).toString();
            } catch (Throwable ignored) {
                key = BuiltInRegistries.ITEM.getKey(item).toString();
            }
        } else {
            key = BuiltInRegistries.ITEM.getKey(item).toString();
        }

        String existing = CACHE_KEYS.putIfAbsent(item, key);
        return existing != null ? existing : key;
    }

    private static Method resolveItemCacheKeyMethod() {
        Method cached = itemCacheKeyMethod;
        if (cached != null || reflectionFailed) {
            return cached;
        }
        synchronized (CuriosKeyCache.class) {
            if (itemCacheKeyMethod != null || reflectionFailed) {
                return itemCacheKeyMethod;
            }
            try {
                Class<?> curiosClass = Class.forName("top.theillusivec4.curios.Curios");
                itemCacheKeyMethod = curiosClass.getMethod("itemCacheKey", ItemStack.class);
            } catch (Throwable ignored) {
                reflectionFailed = true;
            }
            return itemCacheKeyMethod;
        }
    }
}
