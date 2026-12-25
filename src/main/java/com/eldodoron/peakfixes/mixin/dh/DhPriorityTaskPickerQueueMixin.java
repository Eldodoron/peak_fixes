package com.eldodoron.peakfixes.mixin.dh;

import com.eldodoron.peakfixes.util.SizingConcurrentLinkedQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Replaces the {@link ConcurrentLinkedQueue} inside {@code PriorityTaskPicker$Executor}
 * with an O(1) size-tracking variant to eliminate full linked-list traversals in
 * {@code DH-Chunk Update Queue}.
 */
@Mixin(targets = "com.seibel.distanthorizons.core.util.threading.PriorityTaskPicker$Executor", remap = false)
public abstract class DhPriorityTaskPickerQueueMixin {
    @Redirect(
            method = "<init>",
            at = @At(value = "NEW", target = "()Ljava/util/concurrent/ConcurrentLinkedQueue;"),
            remap = false
    )
    private ConcurrentLinkedQueue<?> peakFixes$useSizingQueue() {
        return new SizingConcurrentLinkedQueue<>();
    }
}
