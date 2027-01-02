package com.eldodoron.peakfixes.mixin.jei;

import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Restores legacy AbstractCookingCategory.addExperience(IRecipeExtrasBuilder, RecipeHolder)
 * and addCookTime(IRecipeExtrasBuilder, RecipeHolder) overloads removed in JEI 19.76,
 * preventing NoSuchMethodError crashes in addons such as Avaritia's Delight 1.6.3.
 */
@Mixin(targets = "mezz.jei.library.plugins.vanilla.cooking.AbstractCookingCategory", remap = false)
public abstract class JeiAbstractCookingCompatMixin<T extends AbstractCookingRecipe> {
    @Shadow
    private void addExperience(IRecipeExtrasBuilder builder, float experience, boolean hasFuelOutput) {}

    @Shadow
    private void addCookTime(IRecipeExtrasBuilder builder, int cookTime) {}

    @Unique
    public void addExperience(IRecipeExtrasBuilder builder, RecipeHolder<T> recipeHolder) {
        if (recipeHolder != null && recipeHolder.value() != null) {
            this.addExperience(builder, recipeHolder.value().getExperience(), false);
        }
    }

    @Unique
    public void addCookTime(IRecipeExtrasBuilder builder, RecipeHolder<T> recipeHolder) {
        if (recipeHolder != null && recipeHolder.value() != null) {
            this.addCookTime(builder, recipeHolder.value().getCookingTime());
        }
    }
}
