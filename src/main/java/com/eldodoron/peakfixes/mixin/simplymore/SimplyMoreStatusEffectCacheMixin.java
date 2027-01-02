package com.eldodoron.peakfixes.mixin.simplymore;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches Holder lookups in Simply More's StatusEffectRegistry.getReference()
 * to avoid repeated registry map lookups on every Mob.getTarget() check.
 */
@Mixin(targets = "net.rosemarythyme.simplymore.registry.StatusEffectRegistry", remap = false)
public abstract class SimplyMoreStatusEffectCacheMixin {
    @Unique
    private static final Map<Object, Holder<MobEffect>> peakFixes$HOLDER_CACHE = new ConcurrentHashMap<>();

    @Inject(
            method = "getReference(Ldev/architectury/registry/registries/RegistrySupplier;)Lnet/minecraft/core/Holder;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void peakFixes$getCachedReference(@Coerce Object supplier, CallbackInfoReturnable<Holder<MobEffect>> cir) {
        if (supplier != null) {
            Holder<MobEffect> cached = peakFixes$HOLDER_CACHE.get(supplier);
            if (cached != null) {
                cir.setReturnValue(cached);
            }
        }
    }

    @Inject(
            method = "getReference(Ldev/architectury/registry/registries/RegistrySupplier;)Lnet/minecraft/core/Holder;",
            at = @At("RETURN"),
            require = 0
    )
    private static void peakFixes$cacheReference(@Coerce Object supplier, CallbackInfoReturnable<Holder<MobEffect>> cir) {
        Holder<MobEffect> result = cir.getReturnValue();
        if (supplier != null && result != null) {
            peakFixes$HOLDER_CACHE.putIfAbsent(supplier, result);
        }
    }
}
