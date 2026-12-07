package snownee.autochefsdelight;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

public final class AutochefsDelight {
	public static final String ID = "autochefsdelight";
	public static final String PREVIEW_TAG = "autochefsdelight:preview";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static List<CookingPotRecipe> cookingPotRecipes = List.of();
	private static List<CookingPotRecipe> cookingPotRecipesWithoutContainer = List.of();
	private static List<CookingPotRecipe> cookingPotRecipesWithoutContainerFirst = List.of();
	private static Map<Item, List<CookingPotRecipe>> cookingPotRecipesByContainer = Map.of();

	public static void buildRecipeCache(RecipeManager recipeManager) {
		List<CookingPotRecipe> recipes = recipeManager.getAllRecipesFor(ModRecipeTypes.COOKING.get())
				.stream()
				.filter(Predicate.not(Recipe::isIncomplete))
				.sorted(Comparator.comparingInt((CookingPotRecipe $) -> $.getIngredients().size())
						.thenComparingInt(AutochefsDelight::countSimpleIngredients)
						.reversed())
				.toList();
		cookingPotRecipes = recipes;

		Map<Item, List<CookingPotRecipe>> byContainer = new HashMap<>();
		List<CookingPotRecipe> withoutContainer = new ArrayList<>();
		List<CookingPotRecipe> withContainer = new ArrayList<>();
		for (CookingPotRecipe recipe : recipes) {
			ItemStack container = recipe.getOutputContainer();
			if (container.isEmpty()) {
				withoutContainer.add(recipe);
			} else {
				withContainer.add(recipe);
				byContainer.computeIfAbsent(container.getItem(), $ -> new ArrayList<>()).add(recipe);
			}
		}
		cookingPotRecipesWithoutContainer = List.copyOf(withoutContainer);
		// With an empty container slot nothing can serve a recipe's container, so container-less recipes go first.
		// Recipes that do need a container stay as a fallback.
		List<CookingPotRecipe> withoutContainerFirst = new ArrayList<>(recipes.size());
		withoutContainerFirst.addAll(cookingPotRecipesWithoutContainer);
		withoutContainerFirst.addAll(withContainer);
		cookingPotRecipesWithoutContainerFirst = List.copyOf(withoutContainerFirst);
		// Recipes whose container matches come first; container-less recipes are only a fallback.
		// Both groups keep the original ingredient-count-descending order.
		byContainer.replaceAll(($, list) -> {
			List<CookingPotRecipe> candidates = new ArrayList<>(list.size() + withoutContainer.size());
			candidates.addAll(list);
			candidates.addAll(cookingPotRecipesWithoutContainer);
			return List.copyOf(candidates);
		});
		cookingPotRecipesByContainer = byContainer;
	}

	/**
	 * If the container slot holds an item, returns the recipes whose container matches it first,
	 * followed by container-less recipes as a fallback.
	 * When the slot is empty, container-less recipes come first, followed by the remaining recipes.
	 */
	public static List<CookingPotRecipe> getCookingPotRecipesForContainer(ItemStack container) {
		if (container.isEmpty()) {
			return cookingPotRecipesWithoutContainerFirst;
		}
		List<CookingPotRecipe> candidates = cookingPotRecipesByContainer.get(container.getItem());
		if (candidates != null) {
			return candidates;
		}
		return cookingPotRecipesWithoutContainer;
	}

	private static int countSimpleIngredients(Recipe<?> recipe) {
		return (int) recipe.getIngredients().stream().filter($ -> !$.isEmpty() && !$.requiresTesting()).count();
	}
}
