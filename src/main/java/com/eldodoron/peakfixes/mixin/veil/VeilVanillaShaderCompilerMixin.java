package com.eldodoron.peakfixes.mixin.veil;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Parallelizes Veil's vanilla shader compiler on 4-8+ core CPUs (Veil defaults
 * to {@code max(1, cores / 6)} at {@code MIN_PRIORITY}, which is 1 low-priority
 * thread on 4/6/8-core systems), synchronizes task polling so multi-threaded
 * compilation cannot race on {@code ConcurrentHashMap} iterator removal, and
 * skips malformed double-prefixed {@code shaders/core/shaders/core/} paths.
 */
@Mixin(targets = "foundry.veil.impl.client.render.dynamicbuffer.VanillaShaderCompiler", remap = false)
public abstract class VeilVanillaShaderCompilerMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static final String BAD_DOUBLE_PREFIX = "shaders/core/shaders/core/";

    @ModifyArgs(
            method = "reload",
            at = @At(
                    value = "INVOKE",
                    target = "Lfoundry/veil/impl/ThreadTaskScheduler;<init>(Ljava/lang/String;ILjava/util/function/Supplier;)V"
            ),
            remap = false
    )
    private void peakFixes$parallelizeAndGuardShaderScheduler(Args args) {
        int origThreads = args.get(1);
        int targetThreads = Math.max(origThreads, Math.min(4, Math.max(1, Runtime.getRuntime().availableProcessors() / 2)));
        args.set(1, targetThreads);

        @SuppressWarnings("unchecked")
        Supplier<Runnable> origSupplier = args.get(2);
        if (origSupplier != null) {
            final Object pollLock = new Object();
            Supplier<Runnable> guardedSupplier = () -> {
                final Runnable task;
                synchronized (pollLock) {
                    task = origSupplier.get();
                }
                if (task == null) {
                    return null;
                }
                return () -> {
                    Thread current = Thread.currentThread();
                    if (current.getPriority() < Thread.NORM_PRIORITY) {
                        current.setPriority(Thread.NORM_PRIORITY);
                    }
                    task.run();
                };
            };
            args.set(2, guardedSupplier);
        }

        PEAK_FIXES_LOGGER.info("[PEAK Fixes] Veil VanillaShaderCompiler configured with {} thread(s) (was {}).",
                targetThreads, origThreads);
    }

    @Redirect(
            method = "compileShader",
            at = @At(value = "INVOKE", target = "Ljava/util/Collection;iterator()Ljava/util/Iterator;"),
            remap = false
    )
    private Iterator<?> peakFixes$filterMalformedShaderSources(Collection<?> sources) {
        if (sources == null || sources.isEmpty()) {
            return sources != null ? sources.iterator() : List.of().iterator();
        }
        List<Object> filtered = null;
        for (Object item : sources) {
            boolean skip = false;
            if (item instanceof ResourceLocation rl && rl.getPath().contains(BAD_DOUBLE_PREFIX)) {
                skip = true;
            }
            if (skip) {
                if (filtered == null) {
                    filtered = new ArrayList<>(sources.size());
                    for (Object prev : sources) {
                        if (prev == item) {
                            break;
                        }
                        filtered.add(prev);
                    }
                }
            } else if (filtered != null) {
                filtered.add(item);
            }
        }
        return (filtered != null ? filtered : sources).iterator();
    }
}
