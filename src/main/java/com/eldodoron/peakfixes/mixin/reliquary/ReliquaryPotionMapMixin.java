package com.eldodoron.peakfixes.mixin.reliquary;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Replaces O(n^2) ingredient/effect comparisons and stream allocations in Reliquary's
 * PotionMap initialization with canonical hash-key deduplication.
 */
@Mixin(targets = "reliquary.util.potions.PotionMap", remap = false)
public abstract class ReliquaryPotionMapMixin {
    @Unique
    private static final Logger peakFixes$LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Shadow
    protected static List<?> ingredients;

    @Shadow
    public static List<?> potionCombinations;

    @Shadow
    public static List<?> uniquePotionEssences;

    @Shadow
    public static List<?> uniquePotions;

    @Unique
    private static boolean peakFixes$reflectionReady = false;
    @Unique
    private static boolean peakFixes$reflectionFailed = false;
    @Unique
    private static Method peakFixes$ingredientGetItem;
    @Unique
    private static Method peakFixes$combineIngredients;
    @Unique
    private static Method peakFixes$essenceGetContents;
    @Unique
    private static Method peakFixes$addUniquePotions;
    @Unique
    private static Constructor<?> peakFixes$builderCtor;
    @Unique
    private static Method peakFixes$builderSetIngredients;
    @Unique
    private static Method peakFixes$builderSetContents;
    @Unique
    private static Method peakFixes$builderBuild;
    @Unique
    private static Constructor<?> peakFixes$essenceComparatorCtor;
    @Unique
    private static Object peakFixes$maxEffectCountVal;
    @Unique
    private static Object peakFixes$threeIngredientsVal;
    @Unique
    private static Object peakFixes$differentDurationsVal;
    @Unique
    private static Method peakFixes$configValueGet;

    @Unique
    private static boolean peakFixes$ensureReflection() {
        if (peakFixes$reflectionReady) {
            return !peakFixes$reflectionFailed;
        }
        peakFixes$reflectionReady = true;
        try {
            ClassLoader cl = ReliquaryPotionMapMixin.class.getClassLoader();
            Class<?> ingCls = Class.forName("reliquary.util.potions.PotionIngredient", false, cl);
            Class<?> essCls = Class.forName("reliquary.util.potions.PotionEssence", false, cl);
            Class<?> builderCls = Class.forName("reliquary.util.potions.PotionEssence$Builder", false, cl);
            Class<?> helperCls = Class.forName("reliquary.util.potions.PotionHelper", false, cl);
            Class<?> mapCls = Class.forName("reliquary.util.potions.PotionMap", false, cl);
            Class<?> cmpCls = Class.forName("reliquary.util.potions.PotionEssenceComparator", false, cl);
            Class<?> cfgCls = Class.forName("reliquary.reference.Config", false, cl);

            Class<?> ingArrayCls = java.lang.reflect.Array.newInstance(ingCls, 0).getClass();
            peakFixes$ingredientGetItem = ingCls.getMethod("getItem");
            peakFixes$combineIngredients = helperCls.getDeclaredMethod("combineIngredients", ingArrayCls);
            peakFixes$combineIngredients.setAccessible(true);
            peakFixes$essenceGetContents = essCls.getMethod("getPotionContents");
            peakFixes$addUniquePotions = mapCls.getDeclaredMethod("addUniquePotions", essCls);
            peakFixes$addUniquePotions.setAccessible(true);

            peakFixes$builderCtor = builderCls.getConstructor();
            peakFixes$builderSetIngredients = builderCls.getMethod("setIngredients", ingArrayCls);
            peakFixes$builderSetContents = builderCls.getMethod("setPotionContents", PotionContents.class);
            peakFixes$builderBuild = builderCls.getMethod("build");
            peakFixes$essenceComparatorCtor = cmpCls.getConstructor();

            Object commonCfg = cfgCls.getField("COMMON").get(null);
            Object potionsCfg = commonCfg.getClass().getField("potions").get(commonCfg);
            Field maxEffField = potionsCfg.getClass().getField("maxEffectCount");
            Field threeIngField = potionsCfg.getClass().getField("threeIngredients");
            Field diffDurField = potionsCfg.getClass().getField("differentDurations");
            peakFixes$maxEffectCountVal = maxEffField.get(potionsCfg);
            peakFixes$threeIngredientsVal = threeIngField.get(potionsCfg);
            peakFixes$differentDurationsVal = diffDurField.get(potionsCfg);
            peakFixes$configValueGet = peakFixes$maxEffectCountVal.getClass().getMethod("get");
            return true;
        } catch (Throwable t) {
            peakFixes$reflectionFailed = true;
            peakFixes$LOGGER.warn("[PEAK Fixes] ReliquaryPotionMapMixin reflection failed, falling back to vanilla: {}", t.toString());
            return false;
        }
    }

    @Unique
    private static final class EffectKey {
        private final String[] ids;
        private final int[] amps;
        private final int[] durs; // null when duration is ignored
        private final int hash;

        private EffectKey(String[] ids, int[] amps, int[] durs) {
            this.ids = ids;
            this.amps = amps;
            this.durs = durs;
            int h = Arrays.hashCode(ids);
            h = 31 * h + Arrays.hashCode(amps);
            if (durs != null) {
                h = 31 * h + Arrays.hashCode(durs);
            }
            this.hash = h;
        }

        static EffectKey from(PotionContents contents, boolean includeDuration) {
            List<MobEffectInstance> list = new ArrayList<>();
            for (MobEffectInstance inst : contents.getAllEffects()) {
                list.add(inst);
            }
            int n = list.size();
            Integer[] order = new Integer[n];
            String[] rawIds = new String[n];
            int[] rawAmps = new int[n];
            int[] rawDurs = includeDuration ? new int[n] : null;
            for (int i = 0; i < n; i++) {
                MobEffectInstance inst = list.get(i);
                order[i] = i;
                rawIds[i] = inst.getDescriptionId();
                rawAmps[i] = inst.getAmplifier();
                if (includeDuration) {
                    rawDurs[i] = inst.getDuration();
                }
            }
            if (n > 1) {
                Arrays.sort(order, (a, b) -> {
                    int c = rawIds[a].compareTo(rawIds[b]);
                    if (c != 0) return c;
                    c = Integer.compare(rawAmps[a], rawAmps[b]);
                    if (c != 0) return c;
                    return includeDuration ? Integer.compare(rawDurs[a], rawDurs[b]) : 0;
                });
            }
            String[] ids = new String[n];
            int[] amps = new int[n];
            int[] durs = includeDuration ? new int[n] : null;
            for (int i = 0; i < n; i++) {
                int idx = order[i];
                ids[i] = rawIds[idx];
                amps[i] = rawAmps[idx];
                if (includeDuration) {
                    durs[i] = rawDurs[idx];
                }
            }
            return new EffectKey(ids, amps, durs);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof EffectKey other)) return false;
            return hash == other.hash
                    && Arrays.equals(amps, other.amps)
                    && Arrays.equals(durs, other.durs)
                    && Arrays.equals(ids, other.ids);
        }
    }

    @Unique
    private static final class IngredientSetKey {
        private final int a;
        private final int b;
        private final int c; // -1 for pairs

        IngredientSetKey(int i0, int i1) {
            if (i0 < i1) {
                this.a = i0;
                this.b = i1;
            } else {
                this.a = i1;
                this.b = i0;
            }
            this.c = -1;
        }

        IngredientSetKey(int i0, int i1, int i2) {
            int x = i0, y = i1, z = i2;
            if (x > y) { int t = x; x = y; y = t; }
            if (y > z) { int t = y; y = z; z = t; }
            if (x > y) { int t = x; x = y; y = t; }
            this.a = x;
            this.b = y;
            this.c = z;
        }

        @Override
        public int hashCode() {
            int h = 31 * a + b;
            return 31 * h + c;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof IngredientSetKey other)) return false;
            return a == other.a && b == other.b && c == other.c;
        }
    }

    @Unique
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void peakFixes$tryAddCombination(
            List rawCombos,
            Object candidate,
            PotionContents contents,
            IngredientSetKey ingKey,
            EffectKey fullKey,
            boolean differentDurations,
            Set<IngredientSetKey> seenIngredients,
            Map<EffectKey, EffectKey> firstFullByNoDur
    ) {
        if (seenIngredients.contains(ingKey)) {
            return;
        }
        if (!differentDurations) {
            EffectKey noDurKey = EffectKey.from(contents, false);
            EffectKey existingFull = firstFullByNoDur.get(noDurKey);
            if (existingFull != null && !existingFull.equals(fullKey)) {
                return;
            }
            if (existingFull == null) {
                firstFullByNoDur.put(noDurKey, fullKey);
            }
        }
        seenIngredients.add(ingKey);
        rawCombos.add(candidate);
    }

    @Inject(method = "loadPotionCombinations", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void peakFixes$fastLoadPotionCombinations(CallbackInfo ci) {
        if (!peakFixes$ensureReflection()) {
            return;
        }
        long startNs = System.nanoTime();
        try {
            List rawCombos = potionCombinations;
            rawCombos.clear();

            int n = ingredients.size();
            Object[] ingObjs = ingredients.toArray();
            Item[] items = new Item[n];
            int[] itemIds = new int[n];
            Map<Item, Integer> itemIdMap = new java.util.IdentityHashMap<>(n * 2);
            int nextId = 0;
            for (int i = 0; i < n; i++) {
                ItemStack stack = (ItemStack) peakFixes$ingredientGetItem.invoke(ingObjs[i]);
                Item item = stack.getItem();
                items[i] = item;
                Integer existing = itemIdMap.get(item);
                if (existing == null) {
                    existing = nextId++;
                    itemIdMap.put(item, existing);
                }
                itemIds[i] = existing;
            }

            int maxEffectCount = ((Integer) peakFixes$configValueGet.invoke(peakFixes$maxEffectCountVal)).intValue();
            boolean threeIngredients = Boolean.TRUE.equals(peakFixes$configValueGet.invoke(peakFixes$threeIngredientsVal));
            boolean differentDurations = Boolean.TRUE.equals(peakFixes$configValueGet.invoke(peakFixes$differentDurationsVal));

            Set<IngredientSetKey> seenIngredients = new HashSet<>(1024);
            Map<EffectKey, EffectKey> firstFullByNoDur = new HashMap<>(256);

            Class<?> ingCls = ingObjs.length > 0 ? ingObjs[0].getClass() : Class.forName("reliquary.util.potions.PotionIngredient");
            Object[] pairArr = (Object[]) java.lang.reflect.Array.newInstance(ingCls, 2);
            Object[] tripleArr = threeIngredients ? (Object[]) java.lang.reflect.Array.newInstance(ingCls, 3) : null;

            for (int i = 0; i < n; i++) {
                Item itemI = items[i];
                int idI = itemIds[i];
                Object ingI = ingObjs[i];
                for (int j = i + 1; j < n; j++) {
                    Item itemJ = items[j];
                    if (itemI == itemJ) {
                        continue;
                    }
                    int idJ = itemIds[j];
                    Object ingJ = ingObjs[j];

                    IngredientSetKey ingKey2 = new IngredientSetKey(idI, idJ);
                    if (seenIngredients.contains(ingKey2)) {
                        continue;
                    }

                    pairArr[0] = ingI;
                    pairArr[1] = ingJ;
                    PotionContents c2 = (PotionContents) peakFixes$combineIngredients.invoke(null, (Object) pairArr);
                    if (!c2.hasEffects()) {
                        continue;
                    }
                    int effCount = 0;
                    for (MobEffectInstance ignored : c2.getAllEffects()) {
                        effCount++;
                    }
                    if (effCount > maxEffectCount) {
                        continue;
                    }

                    Object builder2 = peakFixes$builderCtor.newInstance();
                    peakFixes$builderSetIngredients.invoke(builder2, (Object) pairArr.clone());
                    peakFixes$builderSetContents.invoke(builder2, c2);
                    Object e2 = peakFixes$builderBuild.invoke(builder2);
                    EffectKey k2 = EffectKey.from(c2, true);
                    peakFixes$tryAddCombination(rawCombos, e2, c2, ingKey2, k2, differentDurations, seenIngredients, firstFullByNoDur);

                    if (threeIngredients) {
                        tripleArr[0] = ingI;
                        tripleArr[1] = ingJ;
                        for (int k = 0; k < n; k++) {
                            Item itemK = items[k];
                            if (itemK == itemI || itemK == itemJ) {
                                continue;
                            }
                            IngredientSetKey ingKey3 = new IngredientSetKey(idI, idJ, itemIds[k]);
                            if (seenIngredients.contains(ingKey3)) {
                                continue;
                            }
                            tripleArr[2] = ingObjs[k];
                            PotionContents c3 = (PotionContents) peakFixes$combineIngredients.invoke(null, (Object) tripleArr);
                            EffectKey k3 = EffectKey.from(c3, true);
                            if (!k2.equals(k3)) {
                                Object builder3 = peakFixes$builderCtor.newInstance();
                                peakFixes$builderSetIngredients.invoke(builder3, (Object) tripleArr.clone());
                                peakFixes$builderSetContents.invoke(builder3, c3);
                                Object e3 = peakFixes$builderBuild.invoke(builder3);
                                peakFixes$tryAddCombination(rawCombos, e3, c3, ingKey3, k3, differentDurations, seenIngredients, firstFullByNoDur);
                            }
                        }
                    }
                }
            }

            long ms = (System.nanoTime() - startNs) / 1_000_000L;
            peakFixes$LOGGER.info("[PEAK Fixes] Reliquary PotionMap computed {} combination(s) in {} ms.", rawCombos.size(), ms);
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$LOGGER.warn("[PEAK Fixes] ReliquaryPotionMapMixin loadPotionCombinations failed, falling back to vanilla: {}", t.toString());
        }
    }

    @Inject(method = "loadUniquePotions", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void peakFixes$fastLoadUniquePotions(CallbackInfo ci) {
        if (!peakFixes$ensureReflection()) {
            return;
        }
        try {
            List rawUniqueEssences = uniquePotionEssences;
            List rawUniquePotions = uniquePotions;
            rawUniqueEssences.clear();
            rawUniquePotions.clear();

            Set<EffectKey> seen = new HashSet<>(256);
            for (Object essence : potionCombinations) {
                PotionContents contents = (PotionContents) peakFixes$essenceGetContents.invoke(essence);
                EffectKey key = EffectKey.from(contents, true);
                if (seen.add(key)) {
                    rawUniqueEssences.add(essence);
                    peakFixes$addUniquePotions.invoke(null, essence);
                }
            }

            Comparator cmp1 = (Comparator) peakFixes$essenceComparatorCtor.newInstance();
            Comparator cmp2 = (Comparator) peakFixes$essenceComparatorCtor.newInstance();
            rawUniqueEssences.sort(cmp1);
            rawUniquePotions.sort(cmp2);

            peakFixes$LOGGER.info("[PEAK Fixes] Reliquary unique essences={}, unique potions={}.",
                    rawUniqueEssences.size(), rawUniquePotions.size());
            ci.cancel();
        } catch (Throwable t) {
            peakFixes$LOGGER.warn("[PEAK Fixes] ReliquaryPotionMapMixin loadUniquePotions failed, falling back to vanilla: {}", t.toString());
        }
    }
}
