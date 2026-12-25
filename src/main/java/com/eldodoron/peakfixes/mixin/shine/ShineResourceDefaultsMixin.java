package com.eldodoron.peakfixes.mixin.shine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Shine's synchronized monitor read in {@code ShineResourceDefaults.version()}
 * with a volatile field read to eliminate cross-thread contention inside Sodium
 * chunk meshing workers and the Render thread particle loop.
 */
@Mixin(targets = "com.bloom.client.resource.ShineResourceDefaults", remap = false)
public abstract class ShineResourceDefaultsMixin {
    @Shadow(remap = false)
    private static long version;

    @Unique
    private static volatile long peakFixes$volatileVersion = 0L;

    @Inject(method = "<clinit>", at = @At("RETURN"), remap = false)
    private static void peakFixes$syncInitialVersion(CallbackInfo ci) {
        peakFixes$volatileVersion = version;
    }

    @Inject(method = "reload", at = @At("RETURN"), remap = false)
    private static void peakFixes$syncReloadedVersion(CallbackInfo ci) {
        peakFixes$volatileVersion = version;
    }

    /**
     * @author eldodoron
     * @reason Lock-free volatile read of version counter.
     */
    @Overwrite(remap = false)
    public static long version() {
        return peakFixes$volatileVersion;
    }
}
