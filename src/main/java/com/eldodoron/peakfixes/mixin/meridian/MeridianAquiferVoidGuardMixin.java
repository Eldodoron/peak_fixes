package com.eldodoron.peakfixes.mixin.meridian;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Prevents integer overflow/underflow infinite loops in Meridian's aquifer
 * column scan when a void dimension enables aquifers (for example The End
 * with The Beyond installed).
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.arh", remap = false)
public abstract class MeridianAquiferVoidGuardMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;
    @Unique
    private static volatile Field PEAK_FIXES_ARI_FIELD;
    @Unique
    private static volatile Field PEAK_FIXES_AIQ_FIELD;
    @Unique
    private static volatile Method PEAK_FIXES_MIN_Y_METHOD;
    @Unique
    private static volatile Field PEAK_FIXES_SEA_LEVEL_FIELD;

    @Unique
    private int peakFixes$cachedDimMinY = Integer.MIN_VALUE + 1;
    @Unique
    private int peakFixes$cachedOverflowFloor = Integer.MIN_VALUE + 1;
    @Unique
    private boolean peakFixes$resolved;

    @Inject(
            method = "b(II)I",
            at = @At("RETURN"),
            cancellable = true
    )
    private void peakFixes$clampPreliminarySurfaceOverflow(int cellX, int cellZ, CallbackInfoReturnable<Integer> cir) {
        peakFixes$ensureResolved();
        if (cir.getReturnValueI() < peakFixes$cachedOverflowFloor) {
            cir.setReturnValue(Integer.MAX_VALUE);
        }
    }

    @ModifyVariable(
            method = "a(Lcom/leclowndu93150/meridian/obf/aio;IIII)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 2
    )
    private int peakFixes$clampMinY(int minY) {
        peakFixes$ensureResolved();
        return minY < peakFixes$cachedDimMinY ? peakFixes$cachedDimMinY : minY;
    }

    @Unique
    private void peakFixes$ensureResolved() {
        if (peakFixes$resolved || PEAK_FIXES_FAILED) {
            return;
        }
        try {
            if (!PEAK_FIXES_INITIALIZED) {
                initReflection(this);
            }
            if (PEAK_FIXES_FAILED) {
                return;
            }
            Object ari = PEAK_FIXES_ARI_FIELD.get(this);
            if (ari == null) {
                peakFixes$resolved = true;
                return;
            }
            Object aiq = PEAK_FIXES_AIQ_FIELD.get(ari);
            int dimMinY = aiq != null ? (int) PEAK_FIXES_MIN_Y_METHOD.invoke(aiq) : Integer.MIN_VALUE + 1;
            if (dimMinY == Integer.MIN_VALUE) {
                dimMinY = Integer.MIN_VALUE + 1;
            }
            int seaLevel = PEAK_FIXES_SEA_LEVEL_FIELD.getInt(ari);
            int overflowFloor = Math.min(dimMinY, seaLevel);
            if (overflowFloor == Integer.MIN_VALUE) {
                overflowFloor = Integer.MIN_VALUE + 1;
            }
            peakFixes$cachedDimMinY = dimMinY;
            peakFixes$cachedOverflowFloor = overflowFloor;
            peakFixes$resolved = true;
        } catch (Throwable t) {
            PEAK_FIXES_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to resolve Meridian aquifer bounds: {}", t.getMessage());
        }
    }

    @Unique
    private static synchronized void initReflection(Object self) throws ReflectiveOperationException {
        if (PEAK_FIXES_INITIALIZED || PEAK_FIXES_FAILED) {
            return;
        }
        ClassLoader cl = self.getClass().getClassLoader();
        Class<?> ariClass = Class.forName("com.leclowndu93150.meridian.obf.ari", false, cl);
        Class<?> aiqClass = Class.forName("com.leclowndu93150.meridian.obf.aiq", false, cl);
        Field ariField = findField(self.getClass(), "a", ariClass);
        Field aiqField = findField(ariClass, "a", aiqClass);
        Method minYMethod = findIntMethod(aiqClass, "c");
        Field seaLevelField = findField(ariClass, "a", int.class);

        PEAK_FIXES_ARI_FIELD = ariField;
        PEAK_FIXES_AIQ_FIELD = aiqField;
        PEAK_FIXES_MIN_Y_METHOD = minYMethod;
        PEAK_FIXES_SEA_LEVEL_FIELD = seaLevelField;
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
    private static Method findIntMethod(Class<?> owner, String name) throws NoSuchMethodException {
        for (Method m : owner.getDeclaredMethods()) {
            if (name.equals(m.getName()) && m.getParameterCount() == 0 && m.getReturnType() == int.class) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name + "()I");
    }
}
