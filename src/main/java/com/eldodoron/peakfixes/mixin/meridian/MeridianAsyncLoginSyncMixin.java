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
@Mixin(targets = "com.leclowndu93150.meridian.obf.adp", remap = false)
public abstract class MeridianAsyncLoginSyncMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    @Unique
    private static volatile boolean PEAK_FIXES_INITIALIZED;
    @Unique
    private static volatile boolean PEAK_FIXES_FAILED;

    @Unique
    private static volatile Field ADP_PREPARED_FIELD;
    @Unique
    private static volatile Field ADP_HOLDER_FIELD;
    @Unique
    private static volatile Method AQA_GET_METHOD;
    @Unique
    private static volatile Method AQA_CLEAR_METHOD;
    @Unique
    private static volatile Method SLOT_RUN_ASYNC_METHOD;
    @Unique
    private static volatile Method ADP_FALLBACK_LEVEL_METHOD;
    @Unique
    private static volatile Method ADP_BUILD_PAYLOAD_METHOD;
    @Unique
    private static volatile Method ADP_BUILD_PACKETS_METHOD;
    @Unique
    private static volatile Method AGJ_IS_MULTIPLAYER_METHOD;
    @Unique
    private static volatile Method AGJ_PREPARE_LEVEL_METHOD;
    @Unique
    private static volatile Method VR_EXECUTOR_METHOD;

    @SuppressWarnings("unchecked")
    @Inject(
            method = "a(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/leclowndu93150/meridian/obf/adp;a(Lnet/minecraft/server/MinecraftServer;)Lcom/leclowndu93150/meridian/obf/aqa$a;"
            ),
            cancellable = true
    )
    private void peakFixes$asyncMultiplayerWorldgenSync(
            MinecraftServer server,
            net.minecraft.server.level.ServerPlayer player,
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
            if (ADP_PREPARED_FIELD.getBoolean(this)) {
                return;
            }
            boolean multiplayer = (boolean) AGJ_IS_MULTIPLAYER_METHOD.invoke(null, server);
            if (!multiplayer) {
                return;
            }

            ADP_PREPARED_FIELD.setBoolean(this, true);

            List<ServerLevel> levels = new ArrayList<>();
            for (ServerLevel lvl : server.getAllLevels()) {
                levels.add(lvl);
            }

            Object holder = ADP_HOLDER_FIELD.get(this);
            AQA_CLEAR_METHOD.invoke(holder);
            Object slot = AQA_GET_METHOD.invoke(holder, server);
            ServerLevel fallbackLevel = (ServerLevel) ADP_FALLBACK_LEVEL_METHOD.invoke(null, server);
            Executor executor = (Executor) VR_EXECUTOR_METHOD.invoke(null);

            Runnable prepareTask = () -> {
                for (ServerLevel lvl : levels) {
                    if (server.isStopped()) {
                        return;
                    }
                    try {
                        AGJ_PREPARE_LEVEL_METHOD.invoke(null, lvl);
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
                    ADP_BUILD_PAYLOAD_METHOD.invoke(null, slot, fallbackLevel);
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
                            (List<CustomPacketPayload>) ADP_BUILD_PACKETS_METHOD.invoke(null, slot, fallbackLevel);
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
        Class<?> adpClass = self.getClass();
        ClassLoader cl = adpClass.getClassLoader();
        Class<?> aqaClass = Class.forName("com.leclowndu93150.meridian.obf.aqa", false, cl);
        Class<?> slotClass = Class.forName("com.leclowndu93150.meridian.obf.aqa$a", false, cl);
        Class<?> agjClass = Class.forName("com.leclowndu93150.meridian.obf.agj", false, cl);
        Class<?> vrClass = Class.forName("com.leclowndu93150.meridian.obf.vr", false, cl);

        Field preparedField = findField(adpClass, "a", boolean.class);
        Field holderField = findField(adpClass, "a", aqaClass);

        Method aqaGetMethod = findMethod(aqaClass, "a", false, slotClass, Object.class);
        Method aqaClearMethod = findMethod(aqaClass, "a", false, void.class);
        Method slotRunAsyncMethod = findMethod(slotClass, "a", false, CompletableFuture.class, Runnable.class, Executor.class);

        Method adpFallbackLevelMethod = findMethod(adpClass, "a", true, ServerLevel.class, MinecraftServer.class);
        Method adpBuildPayloadMethod = findMethod(adpClass, "a", true, CustomPacketPayload.class, slotClass, ServerLevel.class);
        Method adpBuildPacketsMethod = findMethod(adpClass, "a", true, List.class, slotClass, ServerLevel.class);

        Method agjIsMultiplayerMethod = findMethod(agjClass, "a", true, boolean.class, MinecraftServer.class);
        Method agjPrepareLevelMethod = findMethod(agjClass, "a", true, void.class, ServerLevel.class);
        Method vrExecutorMethod = findMethod(vrClass, "a", true, Executor.class);

        ADP_PREPARED_FIELD = preparedField;
        ADP_HOLDER_FIELD = holderField;
        AQA_GET_METHOD = aqaGetMethod;
        AQA_CLEAR_METHOD = aqaClearMethod;
        SLOT_RUN_ASYNC_METHOD = slotRunAsyncMethod;
        ADP_FALLBACK_LEVEL_METHOD = adpFallbackLevelMethod;
        ADP_BUILD_PAYLOAD_METHOD = adpBuildPayloadMethod;
        ADP_BUILD_PACKETS_METHOD = adpBuildPacketsMethod;
        AGJ_IS_MULTIPLAYER_METHOD = agjIsMultiplayerMethod;
        AGJ_PREPARE_LEVEL_METHOD = agjPrepareLevelMethod;
        VR_EXECUTOR_METHOD = vrExecutorMethod;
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
