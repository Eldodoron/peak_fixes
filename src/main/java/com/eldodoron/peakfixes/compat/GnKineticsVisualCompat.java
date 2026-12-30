package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Predicate;

/**
 * Registers GnKinetics' existing {@code CustomCogWheelVisual} with Flywheel
 * during client setup. Gears n' Kinetics ships a complete Flywheel visual class
 * for its 18 custom cogwheels but omits {@code .visual(...)} in
 * {@code GearsBETypes.CUSTOM_COGWHEELS}, forcing immediate-mode rendering every frame.
 */
public final class GnKineticsVisualCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private GnKineticsVisualCompat() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(GnKineticsVisualCompat::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        if (!PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_GNKINETICS_CUSTOM_COG_VISUAL)) {
            return;
        }
        ModList mods = ModList.get();
        if (!mods.isLoaded("gnkinetics") || !mods.isLoaded("flywheel")) {
            return;
        }
        event.enqueueWork(GnKineticsVisualCompat::registerVisualizer);
    }

    private static void registerVisualizer() {
        try {
            Class<?> gearsBeTypesClass = Class.forName("dev.lopyluna.gnkinetics.register.GearsBETypes");
            Field customCogsField = gearsBeTypesClass.getField("CUSTOM_COGWHEELS");
            Object entry = customCogsField.get(null);
            Method getMethod = entry.getClass().getMethod("get");
            Object rawType = getMethod.invoke(entry);
            if (!(rawType instanceof BlockEntityType<?> beType)) {
                LOGGER.warn("[PEAK Fixes] GnKinetics CUSTOM_COGWHEELS entry did not resolve to a BlockEntityType.");
                return;
            }

            Class<?> visualizerRegistryClass = Class.forName("dev.engine_room.flywheel.api.visualization.VisualizerRegistry");
            Method getVisualizerMethod = visualizerRegistryClass.getMethod("getVisualizer", BlockEntityType.class);
            if (getVisualizerMethod.invoke(null, beType) != null) {
                LOGGER.info("[PEAK Fixes] GnKinetics CUSTOM_COGWHEELS already has a Flywheel visualizer; skipping.");
                return;
            }

            Class<?> visCtxClass = Class.forName("dev.engine_room.flywheel.api.visualization.VisualizationContext");
            Class<?> bracketedBeClass = Class.forName("com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntity");
            Class<?> customCogBlockClass = Class.forName("dev.lopyluna.gnkinetics.content.blocks.kinetics.custom_cogs.CustomCogWheelBlock");
            Method isHollowedMethod = customCogBlockClass.getMethod("isHollowed");
            Class<?> visualClass = Class.forName("dev.lopyluna.gnkinetics.content.blocks.kinetics.custom_cogs.CustomCogWheelVisual");
            MethodHandle ctor = MethodHandles.publicLookup().findConstructor(
                    visualClass,
                    MethodType.methodType(void.class, visCtxClass, bracketedBeClass, float.class)
            ).asType(MethodType.methodType(Object.class, Object.class, Object.class, float.class));

            Class<?> beVisualInterface = Class.forName("dev.engine_room.flywheel.api.visual.BlockEntityVisual");
            Object noopVisual = Proxy.newProxyInstance(
                    beVisualInterface.getClassLoader(),
                    new Class<?>[]{beVisualInterface},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("toString".equals(name)) {
                            return "PeakFixesNoopBlockEntityVisual";
                        }
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(name)) {
                            return proxy == (args != null && args.length == 1 ? args[0] : null);
                        }
                        return null;
                    }
            );

            Class<?> simpleVisClass = Class.forName("dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer");
            Class<?> factoryClass = Class.forName("dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer$Factory");
            Class<?> builderClass = Class.forName("dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer$Builder");

            Object proxyFactory = Proxy.newProxyInstance(
                    factoryClass.getClassLoader(),
                    new Class<?>[]{factoryClass},
                    (proxy, method, args) -> {
                        String name = method.getName();
                        if ("toString".equals(name)) {
                            return "PeakFixesGnKineticsCustomCogWheelVisualFactory";
                        }
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(name)) {
                            return proxy == (args != null && args.length == 1 ? args[0] : null);
                        }
                        if (args != null && args.length >= 2 && args[1] instanceof BlockEntity be
                                && isHollowedCustomCog(be, customCogBlockClass, isHollowedMethod)) {
                            return noopVisual;
                        }
                        return ctor.invokeExact(args[0], args[1], (float) args[2]);
                    }
            );

            Method builderMethod = simpleVisClass.getMethod("builder", BlockEntityType.class);
            Object builder = builderMethod.invoke(null, beType);
            Method setFactory = builderClass.getMethod("factory", factoryClass);
            builder = setFactory.invoke(builder, proxyFactory);
            Method skipVanillaRender = builderClass.getMethod("skipVanillaRender", Predicate.class);
            Predicate<BlockEntity> skipNonHollow = be -> !isHollowedCustomCog(be, customCogBlockClass, isHollowedMethod);
            builder = skipVanillaRender.invoke(builder, skipNonHollow);
            Method apply = builderClass.getMethod("apply");
            apply.invoke(builder);

            LOGGER.info("[PEAK Fixes] Registered Flywheel CustomCogWheelVisual for GnKinetics non-hollow custom cogwheels (hollow fallback enabled).");
        } catch (Throwable t) {
            LOGGER.warn("[PEAK Fixes] Failed to register Flywheel CustomCogWheelVisual for GnKinetics: {}", t.toString());
        }
    }

    private static boolean isHollowedCustomCog(BlockEntity be, Class<?> customCogBlockClass, Method isHollowedMethod) {
        if (be == null) {
            return false;
        }
        try {
            Object block = be.getBlockState().getBlock();
            return customCogBlockClass.isInstance(block) && Boolean.TRUE.equals(isHollowedMethod.invoke(block));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
