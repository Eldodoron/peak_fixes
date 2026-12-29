package com.eldodoron.peakfixes.mixin.meridian;

import com.leclowndu93150.meridian.api.terrain.TreeSpecies;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prevents Meridian from producing crownless bare trunk templates when a probed
 * tree feature yields zero leaf clusters, allowing the renderer to fall back to
 * a crowned tree model instead of drawing vertical log poles.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.hl", remap = false)
public abstract class MeridianTreeCrownGuardMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static final Set<String> PEAK_FIXES_LOGGED_SPECIES = ConcurrentHashMap.newKeySet();
    @Unique
    private static volatile Method PEAK_FIXES_CROWN_LIST_METHOD;
    @Unique
    private static volatile boolean PEAK_FIXES_LOOKUP_FAILED;

    @Inject(
            method = "a(Lcom/leclowndu93150/meridian/obf/he;Lcom/leclowndu93150/meridian/obf/te;Lcom/leclowndu93150/meridian/api/terrain/TreeSpecies;I)Lcom/leclowndu93150/meridian/obf/hl;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void peakFixes$rejectCrownlessTreeTemplate(
            @Coerce Object feature,
            @Coerce Object materialTable,
            TreeSpecies species,
            int step,
            CallbackInfoReturnable<Object> cir
    ) {
        Object result = cir.getReturnValue();
        if (result == null || PEAK_FIXES_LOOKUP_FAILED) {
            return;
        }
        try {
            Method listMethod = PEAK_FIXES_CROWN_LIST_METHOD;
            if (listMethod == null) {
                listMethod = result.getClass().getDeclaredMethod("a");
                // hl has two a() methods: ()Lhl$b; (trunk) and ()Ljava/util/List; (crown boxes)
                if (!List.class.isAssignableFrom(listMethod.getReturnType())) {
                    listMethod = null;
                    for (Method m : result.getClass().getDeclaredMethods()) {
                        if ("a".equals(m.getName()) && m.getParameterCount() == 0
                                && List.class.isAssignableFrom(m.getReturnType())) {
                            listMethod = m;
                            break;
                        }
                    }
                }
                if (listMethod == null) {
                    PEAK_FIXES_LOOKUP_FAILED = true;
                    return;
                }
                listMethod.setAccessible(true);
                PEAK_FIXES_CROWN_LIST_METHOD = listMethod;
            }
            List<?> crown = (List<?>) listMethod.invoke(result);
            if (crown == null || crown.isEmpty()) {
                String kind = species != null ? species.kind() : "unknown";
                if (PEAK_FIXES_LOGGED_SPECIES.add(kind)) {
                    PEAK_FIXES_LOGGER.info("[PEAK Fixes] Rejected crownless Meridian tree template for '{}' (step={}); using crowned fallback.", kind, step);
                }
                cir.setReturnValue(null);
            }
        } catch (Throwable t) {
            PEAK_FIXES_LOOKUP_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to inspect Meridian tree template crown: {}", t.getMessage());
        }
    }
}
