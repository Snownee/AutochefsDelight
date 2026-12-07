package snownee.autochefsdelight;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

public final class AutochefsDelight {
	public static final String ID = "autochefsdelight";
	public static final String PREVIEW_TAG = "autochefsdelight:preview";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static List<RecipeHolder<CookingPotRecipe>> cookingPotRecipes = List.of();
	private static List<RecipeHolder<CookingPotRecipe>> cookingPotRecipesWithoutContainer = List.of();
	private static List<RecipeHolder<CookingPotRecipe>> cookingPotRecipesWithoutContainerFirst = List.of();
	private static Map<Item, List<RecipeHolder<CookingPotRecipe>>> cookingPotRecipesByContainer = Map.of();

	public static void buildRecipeCache(RecipeManager recipeManager) {
		List<RecipeHolder<CookingPotRecipe>> recipes = recipeManager.getAllRecipesFor(ModRecipeTypes.COOKING.get())
				.stream()
				.filter($ -> !$.value().isIncomplete())
				.sorted(Comparator.comparingInt((RecipeHolder<CookingPotRecipe> $) -> $.value().getIngredients().size())
						.thenComparingInt(AutochefsDelight::countSimpleIngredients)
						.reversed())
				.toList();
		cookingPotRecipes = recipes;

		Map<Item, List<RecipeHolder<CookingPotRecipe>>> byContainer = new HashMap<>();
		List<RecipeHolder<CookingPotRecipe>> withoutContainer = new ArrayList<>();
		List<RecipeHolder<CookingPotRecipe>> withContainer = new ArrayList<>();
		for (RecipeHolder<CookingPotRecipe> recipe : recipes) {
			ItemStack container = recipe.value().getOutputContainer();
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
		List<RecipeHolder<CookingPotRecipe>> withoutContainerFirst = new ArrayList<>(recipes.size());
		withoutContainerFirst.addAll(cookingPotRecipesWithoutContainer);
		withoutContainerFirst.addAll(withContainer);
		cookingPotRecipesWithoutContainerFirst = List.copyOf(withoutContainerFirst);
		// Recipes whose container matches come first; container-less recipes are only a fallback.
		// Both groups keep the original ingredient-count-descending order.
		byContainer.replaceAll(($, list) -> {
			List<RecipeHolder<CookingPotRecipe>> candidates = new ArrayList<>(list.size() + withoutContainer.size());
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
	public static List<RecipeHolder<CookingPotRecipe>> getCookingPotRecipesForContainer(ItemStack container) {
		if (container.isEmpty()) {
			return cookingPotRecipesWithoutContainerFirst;
		}
		List<RecipeHolder<CookingPotRecipe>> candidates = cookingPotRecipesByContainer.get(container.getItem());
		if (candidates != null) {
			return candidates;
		}
		return cookingPotRecipesWithoutContainer;
	}

	private static int countSimpleIngredients(RecipeHolder<CookingPotRecipe> recipeHolder) {
		return (int) recipeHolder.value().getIngredients().stream().filter($ -> !$.isEmpty() && !$.requiresTesting()).count();
	}
}
