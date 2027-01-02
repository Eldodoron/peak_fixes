package com.eldodoron.peakfixes.mixin.punchy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Skips ModelPart.render calls inside PunchyArmRenderer.renderArmBase when the
 * VertexConsumer is Punchy's NoVertices sink (used solely during ArmCapture pose capture).
 * ArmCapture.getBuffer still runs beforehand to record the arm pose matrix.
 */
@Mixin(targets = "punchy.client.render.PunchyArmRenderer", remap = false)
public abstract class PunchyArmCaptureSkipRenderMixin {
    @Unique
    private static final Class<?> PEAK_FIXES_NO_VERTICES_CLASS = peakFixes$resolveNoVerticesClass();

    @Unique
    private static Class<?> peakFixes$resolveNoVerticesClass() {
        try {
            return Class.forName("punchy.client.render.NoVertices");
        } catch (Throwable t) {
            return null;
        }
    }

    @Redirect(
            method = "renderArmBase",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"
            )
    )
    private static void peakFixes$skipNoVerticesArmRender(
            ModelPart part,
            PoseStack poseStack,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay
    ) {
        if (consumer != null
                && PEAK_FIXES_NO_VERTICES_CLASS != null
                && consumer.getClass() == PEAK_FIXES_NO_VERTICES_CLASS) {
            return;
        }
        part.render(poseStack, consumer, packedLight, packedOverlay);
    }
}
