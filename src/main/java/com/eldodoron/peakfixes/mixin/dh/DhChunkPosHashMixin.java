package com.eldodoron.peakfixes.mixin.dh;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Avoids boxing and {@code Object[]} allocation in {@code DhChunkPos.hashCode()}.
 */
@Mixin(targets = "com.seibel.distanthorizons.core.pos.DhChunkPos", remap = false)
public abstract class DhChunkPosHashMixin {
    @Shadow(remap = false)
    protected int x;

    @Shadow(remap = false)
    protected int z;

    /**
     * @author eldodoron
     * @reason Allocation-free hash matching Objects.hash(x, z).
     */
    @Overwrite(remap = false)
    public int hashCode() {
        return 31 * (31 + this.x) + this.z;
    }
}
