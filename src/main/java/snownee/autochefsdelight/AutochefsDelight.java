package snownee.autochefsdelight;


import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

public final class AutochefsDelight {
	public static final String ID = "autochefsdelight";
	public static final String PREVIEW_TAG = "autochefsdelight:preview";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static List<RecipeHolder<CookingPotRecipe>> COOKING_POT_RECIPES = List.of();

	public static void buildRecipeCache(RecipeMap recipeMap) {
		COOKING_POT_RECIPES = recipeMap.byType(ModRecipeTypes.COOKING.get())
				.stream()
				.sorted(Comparator.comparingInt((RecipeHolder<CookingPotRecipe> $) -> $.value().input().size()).reversed())
				.toList();
	}
}
