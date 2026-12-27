package com.eldodoron.peakfixes.mixin.twilightforest;

import com.eldodoron.peakfixes.compat.TwilightForestSpawnCache;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips Twilight Forest's {@code structureSpecialSpawns} {@code startsForStructure} lookup
 * in chunks verified to contain zero {@code ControlledSpawns} structure starts.
 */
@Mixin(targets = "twilightforest.events.EntityEvents", remap = false)
public abstract class TwilightForestPotentialSpawnsMixin {
    @Inject(
            method = "structureSpecialSpawns(Lnet/neoforged/neoforge/event/level/LevelEvent$PotentialSpawns;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void peakFixes$skipEmptyControlledSpawns(LevelEvent.PotentialSpawns event, CallbackInfo ci) {
        if (event.getLevel() instanceof ServerLevel serverLevel
                && TwilightForestSpawnCache.isKnownEmpty(serverLevel, event.getPos())) {
            ci.cancel();
        }
    }
}
