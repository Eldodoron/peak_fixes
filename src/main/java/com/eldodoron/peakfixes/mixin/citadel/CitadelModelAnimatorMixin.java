package com.eldodoron.peakfixes.mixin.citadel;

import com.eldodoron.peakfixes.compat.CitadelAnimatorTracker;
import com.eldodoron.peakfixes.compat.PeakFixesCitadelAnimator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

/**
 * Registers each Citadel {@code ModelAnimator} so stale entity references held on singleton
 * entity renderers (Alex's Mobs, Alex's Caves, Ice and Fire, and other Citadel mods) can be
 * released on client dimension unload and logout.
 */
@Mixin(targets = "com.github.alexthe666.citadel.client.model.ModelAnimator", remap = false)
public abstract class CitadelModelAnimatorMixin implements PeakFixesCitadelAnimator {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static volatile Field peakFixes$entityField;

    @Unique
    private static volatile Field peakFixes$correctAnimationField;

    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$disabled = false;

    @Unique
    private static synchronized void peakFixes$initFields(Class<?> animatorClass) {
        if (peakFixes$resolved || peakFixes$disabled) {
            return;
        }
        try {
            Field entity = animatorClass.getDeclaredField("entity");
            entity.setAccessible(true);
            peakFixes$entityField = entity;

            try {
                Field correctAnim = animatorClass.getDeclaredField("correctAnimation");
                correctAnim.setAccessible(true);
                peakFixes$correctAnimationField = correctAnim;
            } catch (NoSuchFieldException ignored) {
                peakFixes$correctAnimationField = null;
            }

            peakFixes$resolved = true;
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Citadel ModelAnimator leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void peakFixes$registerAnimator(CallbackInfo ci) {
        if (!peakFixes$resolved && !peakFixes$disabled) {
            peakFixes$initFields(this.getClass());
        }
        CitadelAnimatorTracker.register(this);
    }

    @Inject(method = "setAnimation", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$guardNullEntity(CallbackInfoReturnable<Boolean> cir) {
        if (peakFixes$disabled || !peakFixes$resolved) {
            return;
        }
        try {
            if (peakFixes$entityField.get(this) == null) {
                if (peakFixes$correctAnimationField != null) {
                    peakFixes$correctAnimationField.setBoolean(this, false);
                }
                cir.setReturnValue(false);
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Citadel ModelAnimator leak cleanup (guard failed): {}", t.toString());
        }
    }

    @Unique
    private void peakFixes$clearFields() throws IllegalAccessException {
        peakFixes$entityField.set(this, null);
        if (peakFixes$correctAnimationField != null) {
            peakFixes$correctAnimationField.setBoolean(this, false);
        }
    }

    @Override
    public boolean peakFixes$clearIfLevel(Object unloadedLevel) {
        if (peakFixes$disabled || !peakFixes$resolved || unloadedLevel == null) {
            return false;
        }
        try {
            Object current = peakFixes$entityField.get(this);
            if (current instanceof Entity entity && entity.level() == unloadedLevel) {
                peakFixes$clearFields();
                return true;
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Citadel ModelAnimator leak cleanup (field access failed): {}", t.toString());
        }
        return false;
    }

    @Override
    public boolean peakFixes$clearIfStaleClientLevel(Object activeLevel) {
        if (peakFixes$disabled || !peakFixes$resolved) {
            return false;
        }
        try {
            Object current = peakFixes$entityField.get(this);
            if (current instanceof Entity entity && entity.level() instanceof ClientLevel cl && cl != activeLevel) {
                peakFixes$clearFields();
                return true;
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Citadel ModelAnimator leak cleanup (sweep failed): {}", t.toString());
        }
        return false;
    }

    @Override
    public boolean peakFixes$clearEntity() {
        if (peakFixes$disabled || !peakFixes$resolved) {
            return false;
        }
        try {
            if (peakFixes$entityField.get(this) != null) {
                peakFixes$clearFields();
                return true;
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Citadel ModelAnimator leak cleanup (field clear failed): {}", t.toString());
        }
        return false;
    }
}
