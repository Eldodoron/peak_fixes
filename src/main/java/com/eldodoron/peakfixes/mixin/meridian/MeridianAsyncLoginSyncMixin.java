package com.eldodoron.peakfixes.mixin.meridian;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Moves Meridian's first multiplayer worldgen sampler preparation off the
 * server thread onto Meridian's background executor before sending the
 * worldgen sync payload to joining players.
 */
@Mixin(targets = "com.leclowndu93150.meridian.obf.wc", remap = false)
public abstract class MeridianAsyncLoginSyncMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;

    @Unique
    private static volatile Field WC_PREPARED_FIELD;
    @Unique
    private static volatile Field WC_HOLDER_FIELD;
    @Unique
    private static volatile Method AHD_GET_METHOD;
    @Unique
    private static volatile Method AHD_CLEAR_METHOD;
    @Unique
    private static volatile Method SLOT_RUN_ASYNC_METHOD;
    @Unique
    private static volatile Method WC_FALLBACK_LEVEL_METHOD;
    @Unique
    private static volatile Method WC_BUILD_PAYLOAD_METHOD;
    @Unique
    private static volatile Method WC_BUILD_PACKETS_METHOD;
    @Unique
    private static volatile Method YM_IS_MULTIPLAYER_METHOD;
    @Unique
    private static volatile Method YM_PREPARE_LEVEL_METHOD;
    @Unique
    private static volatile Method TN_EXECUTOR_METHOD;

    @SuppressWarnings("unchecked")
    @Inject(
            method = "a(Lnet/minecraft/server/MinecraftServer;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$asyncMultiplayerWorldgenSync(
            MinecraftServer server,
            Consumer<CustomPacketPayload> sender,
            CallbackInfo ci
    ) {
        if (PEAK_FIXES_FAILED) {
            return;
        }
        try {
            if (!PEAK_FIXES_INITIALIZED) {
                initReflection(this);
            }
            if (PEAK_FIXES_FAILED) {
                return;
            }
            if (WC_PREPARED_FIELD.getBoolean(this)) {
                return;
            }
            boolean multiplayer = (boolean) YM_IS_MULTIPLAYER_METHOD.invoke(null, server);
            if (!multiplayer) {
                return;
            }

            WC_PREPARED_FIELD.setBoolean(this, true);

            List<ServerLevel> levels = new ArrayList<>();
            for (ServerLevel lvl : server.getAllLevels()) {
                levels.add(lvl);
            }

            Object holder = WC_HOLDER_FIELD.get(this);
            AHD_CLEAR_METHOD.invoke(holder);
            Object slot = AHD_GET_METHOD.invoke(holder, server);
            ServerLevel fallbackLevel = (ServerLevel) WC_FALLBACK_LEVEL_METHOD.invoke(null, server);
            Executor executor = (Executor) TN_EXECUTOR_METHOD.invoke(null);

            Runnable prepareTask = () -> {
                for (ServerLevel lvl : levels) {
                    if (server.isStopped()) {
                        return;
                    }
                    try {
                        YM_PREPARE_LEVEL_METHOD.invoke(null, lvl);
                    } catch (Throwable t) {
                        PEAK_FIXES_LOGGER.warn(
                                "[PEAK Fixes] Failed to prepare Meridian sampler for {}: {}",
                                lvl.dimension().location(),
                                t.getMessage()
                        );
                    }
                }
                if (server.isStopped()) {
                    return;
                }
                try {
                    WC_BUILD_PAYLOAD_METHOD.invoke(null, slot, fallbackLevel);
                } catch (Throwable t) {
                    PEAK_FIXES_LOGGER.error("[PEAK Fixes] Failed to build Meridian worldgen sync payload", t);
                }
            };

            CompletableFuture<?> future = (CompletableFuture<?>) SLOT_RUN_ASYNC_METHOD.invoke(slot, prepareTask, executor);
            future.thenRunAsync(() -> {
                if (server.isStopped()) {
                    return;
                }
                try {
                    List<CustomPacketPayload> packets =
                            (List<CustomPacketPayload>) WC_BUILD_PACKETS_METHOD.invoke(null, slot, fallbackLevel);
                    packets.forEach(sender);
                } catch (Throwable t) {
                    PEAK_FIXES_LOGGER.error("[PEAK Fixes] Failed to dispatch Meridian worldgen sync packets", t);
                }
            }, server).exceptionally(t -> {
                PEAK_FIXES_LOGGER.error("[PEAK Fixes] Meridian async worldgen sync failed", t);
                return null;
            });

            ci.cancel();
        } catch (Throwable t) {
            PEAK_FIXES_FAILED = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Failed to initialize async Meridian login sync: {}", t.getMessage());
        }
    }

    @Unique
    private static synchronized void initReflection(Object self) throws ReflectiveOperationException {
        if (PEAK_FIXES_INITIALIZED || PEAK_FIXES_FAILED) {
            return;
        }
        Class<?> wcClass = self.getClass();
        ClassLoader cl = wcClass.getClassLoader();
        Class<?> ahdClass = Class.forName("com.leclowndu93150.meridian.obf.ahd", false, cl);
        Class<?> slotClass = Class.forName("com.leclowndu93150.meridian.obf.ahd$a", false, cl);
        Class<?> ymClass = Class.forName("com.leclowndu93150.meridian.obf.ym", false, cl);
        Class<?> tnClass = Class.forName("com.leclowndu93150.meridian.obf.tn", false, cl);

        Field preparedField = findField(wcClass, "a", boolean.class);
        Field holderField = findField(wcClass, "a", ahdClass);

        Method ahdGetMethod = findMethod(ahdClass, "a", false, slotClass, Object.class);
        Method ahdClearMethod = findMethod(ahdClass, "a", false, void.class);
        Method slotRunAsyncMethod = findMethod(slotClass, "a", false, CompletableFuture.class, Runnable.class, Executor.class);

        Method wcFallbackLevelMethod = findMethod(wcClass, "a", true, ServerLevel.class, MinecraftServer.class);
        Method wcBuildPayloadMethod = findMethod(wcClass, "a", true, CustomPacketPayload.class, slotClass, ServerLevel.class);
        Method wcBuildPacketsMethod = findMethod(wcClass, "a", true, List.class, slotClass, ServerLevel.class);

        Method ymIsMultiplayerMethod = findMethod(ymClass, "a", true, boolean.class, MinecraftServer.class);
        Method ymPrepareLevelMethod = findMethod(ymClass, "a", true, void.class, ServerLevel.class);
        Method tnExecutorMethod = findMethod(tnClass, "a", true, Executor.class);

        WC_PREPARED_FIELD = preparedField;
        WC_HOLDER_FIELD = holderField;
        AHD_GET_METHOD = ahdGetMethod;
        AHD_CLEAR_METHOD = ahdClearMethod;
        SLOT_RUN_ASYNC_METHOD = slotRunAsyncMethod;
        WC_FALLBACK_LEVEL_METHOD = wcFallbackLevelMethod;
        WC_BUILD_PAYLOAD_METHOD = wcBuildPayloadMethod;
        WC_BUILD_PACKETS_METHOD = wcBuildPacketsMethod;
        YM_IS_MULTIPLAYER_METHOD = ymIsMultiplayerMethod;
        YM_PREPARE_LEVEL_METHOD = ymPrepareLevelMethod;
        TN_EXECUTOR_METHOD = tnExecutorMethod;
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
    private static Method findMethod(
            Class<?> owner,
            String name,
            boolean isStatic,
            Class<?> returnType,
            Class<?>... paramTypes
    ) throws NoSuchMethodException {
        for (Method m : owner.getDeclaredMethods()) {
            if (name.equals(m.getName())
                    && Modifier.isStatic(m.getModifiers()) == isStatic
                    && m.getReturnType() == returnType
                    && Arrays.equals(m.getParameterTypes(), paramTypes)) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(
                owner.getName() + "." + name + Arrays.toString(paramTypes) + " -> " + returnType.getSimpleName()
        );
    }
}
