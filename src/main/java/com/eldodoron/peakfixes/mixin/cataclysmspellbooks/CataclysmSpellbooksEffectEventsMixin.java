package com.eldodoron.peakfixes.mixin.cataclysmspellbooks;

import com.github.L_Ender.cataclysm.init.ModEffect;
import net.acetheeldritchking.cataclysm_spellbooks.registries.CSAttachmentRegistry;
import net.acetheeldritchking.cataclysm_spellbooks.registries.CSPotionEffectRegistry;
import net.acetheeldritchking.cataclysm_spellbooks.util.CSUtils;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes Cataclysm: Spellbooks effect removal/expiry handlers so they check the specific
 * effect being removed or expired, read the matching rage/wrath stack attachment before
 * resetting it, and defer follow-up debuff application out of activeEffects iteration.
 */
@Mixin(targets = "net.acetheeldritchking.cataclysm_spellbooks.events.ServerEvents", remap = false)
public abstract class CataclysmSpellbooksEffectEventsMixin {
    @Inject(method = "onEffectRemove", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$safeOnEffectRemove(MobEffectEvent.Remove event, CallbackInfo ci) {
        ci.cancel();

        LivingEntity entity = event.getEntity();
        Holder<MobEffect> removed = event.getEffect();
        if (entity == null || removed == null || entity.level().isClientSide()) {
            return;
        }

        if (removed.is(CSPotionEffectRegistry.WRATHFUL.getKey())) {
            int stacks = entity.hasData(CSAttachmentRegistry.FORGONE_RAGE)
                    ? entity.getData(CSAttachmentRegistry.FORGONE_RAGE)
                    : 0;
            if (entity.hasData(CSAttachmentRegistry.FORGONE_RAGE)) {
                entity.setData(CSAttachmentRegistry.FORGONE_RAGE, 0);
            }
            peakFixes$schedulePostWrathDebuffs(entity, MobEffects.DARKNESS, stacks);
        } else if (removed.is(CSPotionEffectRegistry.KINGS_WRATH_EFFECT.getKey())) {
            int stacks = entity.hasData(CSAttachmentRegistry.KINGS_WRATH)
                    ? entity.getData(CSAttachmentRegistry.KINGS_WRATH)
                    : 0;
            if (entity.hasData(CSAttachmentRegistry.KINGS_WRATH)) {
                entity.setData(CSAttachmentRegistry.KINGS_WRATH, 0);
            }
            peakFixes$schedulePostWrathDebuffs(entity, ModEffect.EFFECTCURSE_OF_DESERT, stacks);
        }
    }

    @Inject(method = "onEffectExpire", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$safeOnEffectExpire(MobEffectEvent.Expired event, CallbackInfo ci) {
        ci.cancel();

        LivingEntity entity = event.getEntity();
        MobEffectInstance instance = event.getEffectInstance();
        if (entity == null || instance == null || entity.level().isClientSide()) {
            return;
        }

        Holder<MobEffect> expired = instance.getEffect();
        if (expired.is(CSPotionEffectRegistry.CURSED_FRENZY.getKey())) {
            CSUtils.spawnHalberdWindmill(5, 5, 1.0, 0.5, 0.5, 1, entity, entity.level(), 5.0F, 1);
        } else if (expired.is(CSPotionEffectRegistry.WRATHFUL.getKey())) {
            int stacks = entity.hasData(CSAttachmentRegistry.FORGONE_RAGE)
                    ? entity.getData(CSAttachmentRegistry.FORGONE_RAGE)
                    : 0;
            if (entity.hasData(CSAttachmentRegistry.FORGONE_RAGE)) {
                entity.setData(CSAttachmentRegistry.FORGONE_RAGE, 0);
            }
            peakFixes$schedulePostWrathDebuffs(entity, MobEffects.DARKNESS, stacks);
        } else if (expired.is(CSPotionEffectRegistry.KINGS_WRATH_EFFECT.getKey())) {
            int stacks = entity.hasData(CSAttachmentRegistry.KINGS_WRATH)
                    ? entity.getData(CSAttachmentRegistry.KINGS_WRATH)
                    : 0;
            if (entity.hasData(CSAttachmentRegistry.KINGS_WRATH)) {
                entity.setData(CSAttachmentRegistry.KINGS_WRATH, 0);
            }
            peakFixes$schedulePostWrathDebuffs(entity, ModEffect.EFFECTCURSE_OF_DESERT, stacks);
        }
    }

    @Unique
    private static void peakFixes$schedulePostWrathDebuffs(LivingEntity entity, Holder<MobEffect> primaryDebuff, int stacks) {
        MinecraftServer server = entity.getServer();
        if (server == null) {
            return;
        }
        int amp = 1 + Math.max(0, stacks);
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (entity.isAlive() && !entity.isRemoved()) {
                entity.addEffect(new MobEffectInstance(primaryDebuff, 60, 1, false, false, false));
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, amp, false, true, true));
                entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, amp, false, true, true));
            }
        }));
    }
}
