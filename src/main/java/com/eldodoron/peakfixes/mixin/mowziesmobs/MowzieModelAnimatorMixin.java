package com.eldodoron.peakfixes.mixin.mowziesmobs;

import com.eldodoron.peakfixes.compat.MowzieAnimatorTracker;
import com.eldodoron.peakfixes.compat.PeakFixesMowzieAnimator;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Registers each {@code MMModelAnimator} so stale entity references held on singleton
 * entity renderers can be released on client dimension unload and logout.
 */
@Mixin(targets = "com.bobmowzie.mowziesmobs.client.model.tools.MMModelAnimator", remap = false)
public abstract class MowzieModelAnimatorMixin implements PeakFixesMowzieAnimator {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static volatile Field peakFixes$entityField;

    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$disabled = false;

    @Unique
    private static synchronized void peakFixes$initField(Class<?> animatorClass) {
        if (peakFixes$resolved || peakFixes$disabled) {
            return;
        }
        try {
            Field f = animatorClass.getDeclaredField("entity");
            f.setAccessible(true);
            peakFixes$entityField = f;
            peakFixes$resolved = true;
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Mowzie's Mobs animator leak cleanup (reflection failed): {}", t.toString());
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void peakFixes$registerAnimator(CallbackInfo ci) {
        if (!peakFixes$resolved && !peakFixes$disabled) {
            peakFixes$initField(this.getClass());
        }
        MowzieAnimatorTracker.register(this);
    }

    @Override
    public boolean peakFixes$clearIfLevel(Object unloadedLevel) {
        if (peakFixes$disabled || !peakFixes$resolved || unloadedLevel == null) {
            return false;
        }
        try {
            Object current = peakFixes$entityField.get(this);
            if (current instanceof Entity entity && entity.level() == unloadedLevel) {
                peakFixes$entityField.set(this, null);
                return true;
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Mowzie's Mobs animator leak cleanup (field access failed): {}", t.toString());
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
                peakFixes$entityField.set(this, null);
                return true;
            }
        } catch (Throwable t) {
            peakFixes$disabled = true;
            PEAK_FIXES_LOGGER.warn("[PEAK Fixes] Disabling Mowzie's Mobs animator leak cleanup (field clear failed): {}", t.toString());
        }
        return false;
    }
}
