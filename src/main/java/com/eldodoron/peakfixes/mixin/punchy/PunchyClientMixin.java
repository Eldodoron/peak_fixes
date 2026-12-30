package com.eldodoron.peakfixes.mixin.punchy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses Punchy's redundant early retry and delayed settle reload passes
 * triggered from the client tick handler, and logs elapsed duration of the
 * legitimate {@code onResourceReloadBase} pass.
 */
@Mixin(targets = "punchy.client.PunchyClient", remap = false)
public abstract class PunchyClientMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Shadow(remap = false)
    private static boolean RESOURCES_READY;

    @Shadow(remap = false)
    private static int RESOURCE_RELOAD_RETRY_TICKS;

    @Shadow(remap = false)
    private static int RESOURCE_RELOAD_SETTLE_TICKS;

    @Unique
    private static boolean peakFixes$loggedEarly = false;

    @Unique
    private static boolean peakFixes$reloadAttempted = false;

    @Unique
    private static int peakFixes$suppressedSettleCount = 0;

    @Unique
    private static long peakFixes$reloadStartNs = 0L;

    @Inject(method = "lambda$init$0", at = @At("HEAD"), remap = false)
    private static void peakFixes$suppressRedundantTickReloads(CallbackInfo ci) {
        if (!RESOURCES_READY && !peakFixes$reloadAttempted) {
            RESOURCES_READY = true;
            RESOURCE_RELOAD_RETRY_TICKS = 0;
            if (!peakFixes$loggedEarly) {
                peakFixes$loggedEarly = true;
                PEAK_FIXES_LOGGER.info("[PEAK Fixes] Suppressed redundant Punchy early startup reload pass.");
            }
        }
        if (RESOURCES_READY && RESOURCE_RELOAD_SETTLE_TICKS > 0) {
            RESOURCE_RELOAD_SETTLE_TICKS = 0;
            peakFixes$suppressedSettleCount++;
            PEAK_FIXES_LOGGER.info("[PEAK Fixes] Suppressed redundant Punchy delayed settle reload pass (#{}).",
                    peakFixes$suppressedSettleCount);
        }
    }

    @Inject(method = "onResourceReloadBase", at = @At("HEAD"), remap = false)
    private static void peakFixes$markReloadStart(CallbackInfo ci) {
        peakFixes$reloadAttempted = true;
        peakFixes$reloadStartNs = System.nanoTime();
    }

    @Inject(method = "onResourceReloadBase", at = @At("RETURN"), remap = false)
    private static void peakFixes$logReloadDuration(CallbackInfo ci) {
        if (peakFixes$reloadStartNs > 0L) {
            long elapsedMs = (System.nanoTime() - peakFixes$reloadStartNs) / 1_000_000L;
            PEAK_FIXES_LOGGER.info("[PEAK Fixes] Punchy onResourceReloadBase completed in {} ms.", elapsedMs);
            peakFixes$reloadStartNs = 0L;
        }
    }
}
