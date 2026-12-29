package com.eldodoron.peakfixes.mixin.veil;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Enables {@code GL_ARB_shader_image_load_store} whenever Veil injects
 * {@code GL_ARB_shader_storage_buffer_object}. In GLSL versions below 420
 * (such as 330 core or 410 core), {@code readonly} and {@code writeonly}
 * memory qualifiers used on SSBO declarations in {@code indirect_sphere.comp}
 * are reserved words unless {@code GL_ARB_shader_image_load_store} is enabled.
 */
@Mixin(targets = "foundry.veil.api.client.render.shader.ShaderFeature", remap = false)
public abstract class VeilShaderFeatureMixin {
    @Unique
    private static final String PEAK_FIXES_SSBO_EXT = "#extension GL_ARB_shader_storage_buffer_object : require";

    @Unique
    private static final String PEAK_FIXES_IMAGE_LOAD_STORE_EXT = "#extension GL_ARB_shader_image_load_store : enable";

    @Redirect(
            method = "modifyShader",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/List;add(Ljava/lang/Object;)Z"
            ),
            remap = false
    )
    private boolean peakFixes$enableMemoryQualifiersForSsbo(List<Object> directives, Object directive) {
        if (PEAK_FIXES_SSBO_EXT.equals(directive) && !directives.contains(PEAK_FIXES_IMAGE_LOAD_STORE_EXT)) {
            directives.add(PEAK_FIXES_IMAGE_LOAD_STORE_EXT);
        }
        return directives.add(directive);
    }
}
