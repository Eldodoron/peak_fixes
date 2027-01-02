package com.eldodoron.peakfixes.mixin.shine;

import com.eldodoron.peakfixes.compat.ShineUniformCacheCleaner;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears Shine's cached OpenGL uniform locations after GameRenderer reloads
 * shaders so recreated program IDs never receive mismatched uniform uploads.
 */
@Mixin(GameRenderer.class)
public abstract class ShineUniformCacheReloadMixin {
    @Inject(method = "reloadShaders", at = @At("TAIL"), require = 0)
    private void peakFixes$clearShineUniformCache(ResourceProvider resourceProvider, CallbackInfo ci) {
        ShineUniformCacheCleaner.clearOnShaderReload();
    }
}
