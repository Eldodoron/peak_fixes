package com.eldodoron.peakfixes.mixin.alexscaves;

import com.eldodoron.peakfixes.compat.AlexsCavesStructureCheck;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalStructure;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Tracks entry/exit around Alex's Caves' HEAD findGenerationPoint biome-scan
 * hooks so {@link AlexsCavesFastGetBiomesWithinMixin} can short-circuit when no
 * Alex's Caves biome exists within the search radius.
 */
@Mixin(value = {
        RuinedPortalStructure.class,
        MineshaftStructure.class,
        ShipwreckStructure.class,
        JigsawStructure.class
}, priority = 500)
public abstract class AlexsCavesFastStructureGuardMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"))
    private void peakFixes$enterAcStructureCheck(
            Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        Object self = this;
        int expectedRadius;
        boolean abyssalOnly = false;
        if (self instanceof RuinedPortalStructure) {
            expectedRadius = 80;
        } else if (self instanceof ShipwreckStructure) {
            expectedRadius = 29;
            abyssalOnly = true;
        } else {
            expectedRadius = 50;
        }
        AlexsCavesStructureCheck.enter(context.seed(), context.biomeSource(), expectedRadius, abyssalOnly);
    }

    @Inject(method = "findGenerationPoint", at = @At("RETURN"))
    private void peakFixes$exitAcStructureCheck(
            Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        AlexsCavesStructureCheck.exit();
    }
}
