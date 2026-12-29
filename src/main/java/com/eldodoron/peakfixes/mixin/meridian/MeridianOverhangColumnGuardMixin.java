package com.eldodoron.peakfixes.mixin.meridian;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Skips Meridian's coarse (step > 4) solid 4x4 overhang column stretch when the
 * overhang material is non-opaque (translucent or cutout foliage such as tree
 * leaves), preventing dense forests from rendering as solid vertical pillars
 * while preserving solid building overhangs such as towers.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.ii", remap = false)
public abstract class MeridianOverhangColumnGuardMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;
    @Unique
    private static volatile Field PEAK_FIXES_TILE_FIELD;
    @Unique
    private static volatile Field PEAK_FIXES_STEP_FIELD;
    @Unique
    private static volatile Field PEAK_FIXES_OVERHANG_FIELD;
    @Unique
    private static volatile Method PEAK_FIXES_TRANSLUCENT_METHOD;
    @Unique
    private static volatile Method PEAK_FIXES_DOUBLE_SIDED_METHOD;

    @Inject(
            method = "a(IIILcom/leclowndu93150/meridian/obf/ln;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$skipFoliageOverhangPillars(int idx, int bx, int bz, @Coerce Object light, CallbackInfo ci) {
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
            int step = PEAK_FIXES_STEP_FIELD.getInt(tile);
            if (step <= 4) {
                return;
            }
            Object[] overhangs = (Object[]) PEAK_FIXES_OVERHANG_FIELD.get(tile);
            if (overhangs == null || idx < 0 || idx >= overhangs.length) {
                return;
            }
            Object appearance = overhangs[idx];
            if (appearance == null) {
                return;
            }
            boolean translucent = (boolean) PEAK_FIXES_TRANSLUCENT_METHOD.invoke(appearance);
            boolean cutout = (boolean) PEAK_FIXES_DOUBLE_SIDED_METHOD.invoke(appearance);
            if (translucent || cutout) {
                ci.cancel();
            }
        } catch (Throwable t) {
            PEAK_FIXES_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to inspect Meridian overhang column material: {}", t.getMessage());
        }
    }

    @Unique
    private static synchronized void initReflection(Object self) throws ReflectiveOperationException {
        if (PEAK_FIXES_INITIALIZED || PEAK_FIXES_FAILED) {
            return;
        }
        Class<?> irClass = Class.forName("com.leclowndu93150.meridian.obf.ir", false, self.getClass().getClassLoader());
        Class<?> hmClass = Class.forName("com.leclowndu93150.meridian.obf.hm", false, self.getClass().getClassLoader());

        Field tileField = findField(self.getClass(), "a", irClass);
        Field stepField = findField(irClass, "a", int.class);
        Field overhangField = findField(irClass, "e", hmClass.arrayType());
        Method translucentMethod = findBoolMethod(hmClass, "a");
        Method doubleSidedMethod = findBoolMethod(hmClass, "b");

        PEAK_FIXES_TILE_FIELD = tileField;
        PEAK_FIXES_STEP_FIELD = stepField;
        PEAK_FIXES_OVERHANG_FIELD = overhangField;
        PEAK_FIXES_TRANSLUCENT_METHOD = translucentMethod;
        PEAK_FIXES_DOUBLE_SIDED_METHOD = doubleSidedMethod;
        PEAK_FIXES_INITIALIZED = true;
    }

    @Unique
    private static Field findField(Class<?> owner, String name, Class<?> type) throws NoSuchFieldException {
        for (Field f : owner.getDeclaredFields()) {
            if (name.equals(f.getName()) && f.getType() == type) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new NoSuchFieldException(owner.getName() + "." + name + ":" + type.getSimpleName());
    }

    @Unique
    private static Method findBoolMethod(Class<?> owner, String name) throws NoSuchMethodException {
        for (Method m : owner.getDeclaredMethods()) {
            if (name.equals(m.getName()) && m.getParameterCount() == 0 && m.getReturnType() == boolean.class) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name + "()Z");
    }
}
