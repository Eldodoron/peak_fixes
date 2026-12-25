package com.eldodoron.peakfixes.mixin.dh;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.locks.LockSupport;

/**
 * Prevents {@code ChunkUpdateQueueManager.runQueueingLoop()} from busy-waiting at 100% of a CPU core
 * when {@code preUpdateQueue} is empty and {@code updateQueue} cannot dispatch due to debounce or
 * executor backpressure.
 */
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager", remap = false)
public abstract class DhQueueSpinThrottleMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static final long PEAK_FIXES_PARK_NANOS = 2_000_000L;

    @Unique
    private static volatile MethodHandle peakFixes$updateQueueGetter;

    @Unique
    private static volatile MethodHandle peakFixes$preUpdateQueueGetter;

    @Unique
    private static volatile MethodHandle peakFixes$getQueuedCount;

    @Unique
    private static volatile boolean peakFixes$handlesResolved = false;

    @Unique
    private static volatile boolean peakFixes$disabled = false;

    @Unique
    private int peakFixes$preCountBefore;

    @Unique
    private int peakFixes$updateCountBefore;

    @Unique
    private static synchronized void peakFixes$initHandles(Class<?> managerClass) {
        if (peakFixes$handlesResolved || peakFixes$disabled) {
            return;
        }
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Field updateField = managerClass.getField("updateQueue");
            Field preUpdateField = managerClass.getField("preUpdateQueue");
            Class<?> queueClass = updateField.getType();
            Method queuedCountMethod = queueClass.getMethod("getQueuedCount");

            peakFixes$updateQueueGetter = lookup.unreflectGetter(updateField)
                    .asType(MethodType.methodType(Object.class, Object.class));
            peakFixes$preUpdateQueueGetter = lookup.unreflectGetter(preUpdateField)
                    .asType(MethodType.methodType(Object.class, Object.class));
            peakFixes$getQueuedCount = lookup.unreflect(queuedCountMethod)
                    .asType(MethodType.methodType(int.class, Object.class));
            peakFixes$handlesResolved = true;
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling DH queue spin throttle (handle resolution failed): {}", t.toString());
        }
    }

    @Unique
    private int peakFixes$readQueueCount(MethodHandle fieldGetter) {
        try {
            Object queue = fieldGetter.invokeExact((Object) this);
            if (queue == null) {
                return 0;
            }
            return (int) peakFixes$getQueuedCount.invokeExact(queue);
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling DH queue spin throttle (invocation failed): {}", t.toString());
            return 0;
        }
    }

    @Inject(method = "processQueue", at = @At("HEAD"), remap = false)
    private void peakFixes$captureQueueCounts(CallbackInfo ci) {
        if (peakFixes$disabled) {
            return;
        }
        if (!peakFixes$handlesResolved) {
            peakFixes$initHandles(this.getClass());
            if (peakFixes$disabled) {
                return;
            }
        }
        peakFixes$preCountBefore = peakFixes$readQueueCount(peakFixes$preUpdateQueueGetter);
        peakFixes$updateCountBefore = peakFixes$readQueueCount(peakFixes$updateQueueGetter);
    }

    @Inject(method = "processQueue", at = @At("RETURN"), remap = false)
    private void peakFixes$parkWhenIdleOnDebounce(CallbackInfo ci) {
        if (peakFixes$disabled || !peakFixes$handlesResolved) {
            return;
        }
        if (peakFixes$preCountBefore != 0) {
            return;
        }
        int preCountAfter = peakFixes$readQueueCount(peakFixes$preUpdateQueueGetter);
        if (preCountAfter != 0) {
            return;
        }
        int updateCountAfter = peakFixes$readQueueCount(peakFixes$updateQueueGetter);
        if (updateCountAfter > 0 && updateCountAfter >= peakFixes$updateCountBefore) {
            LockSupport.parkNanos(PEAK_FIXES_PARK_NANOS);
        }
    }
}
