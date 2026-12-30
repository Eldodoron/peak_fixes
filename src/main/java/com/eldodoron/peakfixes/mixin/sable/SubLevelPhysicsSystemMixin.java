package com.eldodoron.peakfixes.mixin.sable;

import com.eldodoron.peakfixes.sable.PeakFixesSablePipeline;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;

/**
 * Skips Sable's substep physics loop and {@code ForgeSablePostPhysicsTickEvent} dispatch
 * in dimensions with zero sublevels, zero arbitrary objects, zero contraptions, zero
 * pending wake-ups/collisions, and zero standalone rope or box bodies.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem", remap = false)
public abstract class SubLevelPhysicsSystemMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static volatile MethodHandle peakFixes$pipelineGetter;

    @Unique
    private static volatile MethodHandle peakFixes$arbitraryObjectsGetter;

    @Unique
    private static volatile MethodHandle peakFixes$queuedWakeUpsGetter;

    @Unique
    private static volatile MethodHandle peakFixes$getAllSubLevels;

    @Unique
    private static volatile MethodHandle peakFixes$processSubLevelRemovals;

    @Unique
    private static volatile boolean peakFixes$handlesResolved = false;

    @Unique
    private static volatile boolean peakFixes$disabled = false;

    @Unique
    private static synchronized void peakFixes$initHandles(Class<?> systemClass, Class<?> containerClass) {
        if (peakFixes$handlesResolved || peakFixes$disabled) {
            return;
        }
        try {
            Field pipelineField = systemClass.getDeclaredField("pipeline");
            pipelineField.setAccessible(true);
            Field arbitraryObjectsField = systemClass.getDeclaredField("arbitraryObjects");
            arbitraryObjectsField.setAccessible(true);
            Field queuedWakeUpsField = systemClass.getDeclaredField("queuedWakeUps");
            queuedWakeUpsField.setAccessible(true);
            Method getAllSubLevelsMethod = containerClass.getMethod("getAllSubLevels");
            Method processRemovalsMethod = containerClass.getMethod("processSubLevelRemovals");

            peakFixes$pipelineGetter = MethodHandles.lookup().unreflectGetter(pipelineField)
                    .asType(MethodType.methodType(Object.class, Object.class));
            peakFixes$arbitraryObjectsGetter = MethodHandles.lookup().unreflectGetter(arbitraryObjectsField)
                    .asType(MethodType.methodType(Collection.class, Object.class));
            peakFixes$queuedWakeUpsGetter = MethodHandles.lookup().unreflectGetter(queuedWakeUpsField)
                    .asType(MethodType.methodType(Collection.class, Object.class));
            peakFixes$getAllSubLevels = MethodHandles.publicLookup().unreflect(getAllSubLevelsMethod)
                    .asType(MethodType.methodType(List.class, Object.class));
            peakFixes$processSubLevelRemovals = MethodHandles.publicLookup().unreflect(processRemovalsMethod)
                    .asType(MethodType.methodType(void.class, Object.class));
            peakFixes$handlesResolved = true;
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Sable empty-dimension physics skip (handle resolution failed): {}", t.toString());
        }
    }

    @Inject(method = "tickPipelinePhysics", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$skipEmptyDimensionPhysics(@Coerce Object container, CallbackInfo ci) {
        if (peakFixes$disabled || container == null) {
            return;
        }
        if (!peakFixes$handlesResolved) {
            peakFixes$initHandles(this.getClass(), container.getClass());
            if (peakFixes$disabled) {
                return;
            }
        }
        try {
            List<?> subLevels = (List<?>) peakFixes$getAllSubLevels.invokeExact(container);
            Collection<?> arbitrary = (Collection<?>) peakFixes$arbitraryObjectsGetter.invokeExact((Object) this);
            Collection<?> wakeUps = (Collection<?>) peakFixes$queuedWakeUpsGetter.invokeExact((Object) this);
            if (subLevels != null && subLevels.isEmpty()
                    && (arbitrary == null || arbitrary.isEmpty())
                    && (wakeUps == null || wakeUps.isEmpty())) {
                Object pipe = peakFixes$pipelineGetter.invokeExact((Object) this);
                if (pipe instanceof PeakFixesSablePipeline sablePipe && sablePipe.peakFixes$isIdle()) {
                    peakFixes$processSubLevelRemovals.invokeExact(container);
                    ci.cancel();
                }
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Sable empty-dimension physics skip (invocation failed): {}", t.toString());
        }
    }
}
