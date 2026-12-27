package com.eldodoron.peakfixes.mixin.simplyswords;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Set;

/**
 * Replaces Simply Swords' globally synchronized, stream-allocating {@code isIncapacitated}
 * check with a lock-free snapshot lookup and empty-effects fast-exit.
 */
@Mixin(targets = "net.sweenus.simplyswords.api.IncapacitatingStatusEffectRegistry", remap = false)
public abstract class SimplySwordsIncapacitatedMixin {
    @Shadow(remap = false)
    @Final
    private static Set<ResourceLocation> EFFECTS;

    @Unique
    private static volatile Set<ResourceLocation> peakFixes$snapshot = Set.of();

    @Inject(method = "register", at = @At("RETURN"), remap = false)
    private static void peakFixes$refreshSnapshot(ResourceLocation id, CallbackInfo ci) {
        peakFixes$snapshot = Set.copyOf(EFFECTS);
    }

    /**
     * @author eldodoron
     * @reason Lock-free check avoiding global synchronization and Stream/lambda allocations per entity tick.
     */
    @Overwrite(remap = false)
    public static boolean isIncapacitated(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        Set<ResourceLocation> snapshot = peakFixes$snapshot;
        if (snapshot.isEmpty()) {
            return false;
        }
        Map<Holder<MobEffect>, MobEffectInstance> active = entity.getActiveEffectsMap();
        if (active == null || active.isEmpty()) {
            return false;
        }
        for (Holder<MobEffect> holder : active.keySet()) {
            ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(holder.value());
            if (id != null && snapshot.contains(id)) {
                return true;
            }
        }
        return false;
    }
}
