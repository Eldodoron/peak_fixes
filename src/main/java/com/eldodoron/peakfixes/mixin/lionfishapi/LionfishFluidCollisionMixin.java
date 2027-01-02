package com.eldodoron.peakfixes.mixin.lionfishapi;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Priority marker mixin that gates LionfishAPI's fluidCollision rewrite in PeakFixesMixinPlugin.
 * Runs at priority 1500 so postApply sees LionfishAPI's merged handler method on Entity.
 */
@Mixin(value = Entity.class, priority = 1500)
public abstract class LionfishFluidCollisionMixin {}
