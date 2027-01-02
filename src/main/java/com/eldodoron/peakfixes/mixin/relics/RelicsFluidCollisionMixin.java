package com.eldodoron.peakfixes.mixin.relics;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Priority marker mixin that gates Relics' fluidCollision rewrite in PeakFixesMixinPlugin.
 * Runs at priority 1500 so postApply sees Relics' merged handler method on Entity.
 */
@Mixin(value = Entity.class, priority = 1500)
public abstract class RelicsFluidCollisionMixin {}
