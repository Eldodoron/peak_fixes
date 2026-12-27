package com.eldodoron.peakfixes.sable;

import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Zero-dependency helper for checking whether a {@link Level} currently contains zero Sable sublevels.
 * MethodHandles are stored as {@code static final} fields in a lazy holder class so C2 can inline
 * {@code invokeExact} without {@code invokeExact_MT} trampoline overhead.
 */
public final class SableFastPath {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static volatile boolean disabled = false;

    private static final class Handles {
        static final Class<?> HOLDER_CLASS;
        static final MethodHandle GET_CONTAINER;
        static final MethodHandle GET_ALL_SUBLEVELS;
        static final boolean OK;

        static {
            Class<?> holder = null;
            MethodHandle getContainer = null;
            MethodHandle getAll = null;
            boolean ok = false;
            try {
                holder = Class.forName("dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder");
                Class<?> containerClass = Class.forName("dev.ryanhcode.sable.api.sublevel.SubLevelContainer");
                Method getContainerMethod = holder.getMethod("sable$getPlotContainer");
                Method getAllMethod = containerClass.getMethod("getAllSubLevels");

                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                getContainer = lookup.unreflect(getContainerMethod)
                        .asType(MethodType.methodType(Object.class, Object.class));
                getAll = lookup.unreflect(getAllMethod)
                        .asType(MethodType.methodType(List.class, Object.class));
                ok = true;
            } catch (Throwable t) {
                disabled = true;
                LOGGER.warn("[PEAK Fixes] Disabling Sable empty-entity-getter fast path: {}", t.toString());
            }
            HOLDER_CLASS = holder;
            GET_CONTAINER = getContainer;
            GET_ALL_SUBLEVELS = getAll;
            OK = ok;
        }
    }

    private SableFastPath() {}

    public static boolean hasNoSubLevels(Level level) {
        if (disabled || level == null || !Handles.OK) {
            return false;
        }
        if (!Handles.HOLDER_CLASS.isInstance(level)) {
            return false;
        }
        try {
            Object container = Handles.GET_CONTAINER.invokeExact((Object) level);
            if (container == null) {
                return true;
            }
            List<?> subLevels = (List<?>) Handles.GET_ALL_SUBLEVELS.invokeExact(container);
            return subLevels == null || subLevels.isEmpty();
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Sable empty-entity-getter fast path (runtime error): {}", t.toString());
            return false;
        }
    }
}
