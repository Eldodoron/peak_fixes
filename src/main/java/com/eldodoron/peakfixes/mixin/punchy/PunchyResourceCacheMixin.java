package com.eldodoron.peakfixes.mixin.punchy;

import com.eldodoron.peakfixes.punchy.CachingPunchyResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wraps the {@link ResourceManager} passed into {@code PunchyClient.onResourceReloadBase}
 * with a per-reload {@link CachingPunchyResourceManager} to avoid redundant pack directory
 * walks and emit per-path timing diagnostics.
 */
@Mixin(targets = "punchy.client.PunchyClient", remap = false)
public abstract class PunchyResourceCacheMixin {
    @Unique
    private static final Logger PEAK_FIXES_LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    @Unique
    private static final ThreadLocal<CachingPunchyResourceManager> PEAK_FIXES_CACHE = new ThreadLocal<>();

    @ModifyVariable(method = "onResourceReloadBase", at = @At("HEAD"), argsOnly = true, remap = false)
    private static ResourceManager peakFixes$wrapResourceManager(ResourceManager manager) {
        if (manager == null || manager instanceof CachingPunchyResourceManager) {
            return manager;
        }
        CachingPunchyResourceManager cached = new CachingPunchyResourceManager(manager);
        PEAK_FIXES_CACHE.set(cached);
        return cached;
    }

    @Inject(method = "onResourceReloadBase", at = @At("RETURN"), remap = false)
    private static void peakFixes$logResourceScanSummary(CallbackInfo ci) {
        CachingPunchyResourceManager cached = PEAK_FIXES_CACHE.get();
        PEAK_FIXES_CACHE.remove();
        if (cached != null) {
            cached.logSummary(PEAK_FIXES_LOGGER);
        }
    }
}
