package snownee.autochefsdelight.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import snownee.autochefsdelight.AutochefsDelight;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.registry.ModBlocks;

public class CookingPotGameTest {
	private static final BlockPos POT_POS = new BlockPos(3, 2, 3);

	@GameTest
	public void potCooksGoldenApple(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "sugar should be consumed");
		assertOutput(helper, pot, Items.GOLDEN_APPLE);
		helper.succeed();
	}

	@GameTest
	public void potConsumesDuplicateIngredients(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE, 2));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "both apples should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "sugar should be consumed");
		assertOutput(helper, pot, Items.CAKE);
		helper.succeed();
	}

	@GameTest
	public void potDoesNotCookWithoutHeat(GameTestHelper helper) {
		helper.setBlock(POT_POS, ModBlocks.COOKING_POT.get());
		CookingPotBlockEntity pot = helper.getBlockEntity(POT_POS, CookingPotBlockEntity.class);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).is(Items.APPLE), "apple should not be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).is(Items.SUGAR), "sugar should not be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(), "output should stay empty");
		helper.succeed();
	}

	@GameTest
	public void potCooksSlowRecipe(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.CARROT));

		tickPot(helper, pot, 20);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "carrot should be consumed");
		assertOutput(helper, pot, Items.BAKED_POTATO);
		helper.succeed();
	}

	@GameTest
	public void potStopsCookingWhenInputRemovedMidway(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.CARROT));

		tickPot(helper, pot, 5);
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(),
				"recipe with cookingtime 20 must not finish after 5 ticks");

		pot.getInventory().setStackInSlot(1, ItemStack.EMPTY);
		tickPot(helper, pot, 20);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).is(Items.APPLE), "apple should remain");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "carrot should stay removed");
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(),
				"removing an ingredient must stop the recipe");
		helper.succeed();
	}

	@GameTest
	public void potSwitchesRecipeWhenInputChangesMidway(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.CARROT));

		tickPot(helper, pot, 5);
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(),
				"recipe with cookingtime 20 must not finish after 5 ticks");

		pot.getInventory().setStackInSlot(1, new ItemStack(Items.BEETROOT));
		tickPot(helper, pot, 20);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "beetroot should be consumed");
		assertOutput(helper, pot, Items.BREAD);
		helper.succeed();
	}

	@GameTest
	public void potStartsCookingWhenInputCompletedMidway(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));

		tickPot(helper, pot, 5);
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(),
				"apple alone must not cook");

		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));
		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "sugar should be consumed");
		assertOutput(helper, pot, Items.GOLDEN_APPLE);
		helper.succeed();
	}

	@GameTest
	public void potKeepsMealWhenOutputIsFull(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT, new ItemStack(Items.GOLDEN_APPLE, 64));
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "sugar should be consumed");
		ItemStack output = pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
		helper.assertTrue(output.is(Items.GOLDEN_APPLE) && output.getCount() == 64, "full output must stay at 64, got " + output);
		ItemStack meal = pot.getInventory().getStackInSlot(CookingPotBlockEntity.MEAL_DISPLAY_SLOT);
		helper.assertTrue(meal.is(Items.GOLDEN_APPLE) && meal.getCount() == 1,
				"meal should wait in the display slot, got " + meal);

		pot.getInventory().setStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT, new ItemStack(Items.GOLDEN_APPLE, 63));
		tickPot(helper, pot, 1);

		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.MEAL_DISPLAY_SLOT).isEmpty(),
				"meal should move once output space opens");
		output = pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
		helper.assertTrue(output.is(Items.GOLDEN_APPLE) && output.getCount() == 64,
				"output should be refilled to 64, got " + output);
		helper.succeed();
	}

	@GameTest
	public void potPrefersRecipesWithMatchingContainer(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BOWL));
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.SUGAR));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.EGG));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "sugar should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "egg should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT).isEmpty(),
				"the bowl should be consumed to serve the meal");
		// sweet_baked_potato uses the same ingredients but needs no container, so the bowl recipe must win
		assertOutput(helper, pot, Items.BREAD);
		helper.succeed();
	}

	@GameTest
	public void potFallsBackToRecipesWithoutContainer(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BOWL));
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.APPLE));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.SUGAR));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "apple should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "sugar should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT).is(Items.BOWL),
				"the bowl should stay untouched when no recipe uses it");
		assertOutput(helper, pot, Items.GOLDEN_APPLE);
		helper.succeed();
	}

	@GameTest
	public void potPrefersRecipesWithoutContainerWhenContainerSlotIsEmpty(GameTestHelper helper) {
		CookingPotBlockEntity pot = placeHeatedPot(helper);
		pot.getInventory().setStackInSlot(0, new ItemStack(Items.SUGAR));
		pot.getInventory().setStackInSlot(1, new ItemStack(Items.EGG));

		tickPot(helper, pot, 5);

		helper.assertTrue(pot.getInventory().getStackInSlot(0).isEmpty(), "sugar should be consumed");
		helper.assertTrue(pot.getInventory().getStackInSlot(1).isEmpty(), "egg should be consumed");
		// bowl_sweet_bread uses the same ingredients but needs a bowl, which the empty slot cannot provide,
		// so the container-less sweet_baked_potato must win
		assertOutput(helper, pot, Items.BAKED_POTATO);
		helper.succeed();
	}

	private static CookingPotBlockEntity placeHeatedPot(GameTestHelper helper) {
		helper.assertTrue(!AutochefsDelight.cookingPotRecipes.isEmpty(), "cooking pot recipe cache is empty");
		helper.setBlock(POT_POS.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
		helper.setBlock(POT_POS, ModBlocks.COOKING_POT.get());
		return helper.getBlockEntity(POT_POS, CookingPotBlockEntity.class);
	}

	private static void tickPot(GameTestHelper helper, CookingPotBlockEntity pot, int ticks) {
		BlockState state = helper.getBlockState(POT_POS);
		BlockPos absolutePos = helper.absolutePos(POT_POS);
		for (int i = 0; i < ticks; i++) {
			CookingPotBlockEntity.cookingTick(helper.getLevel(), absolutePos, state, pot);
		}
	}

	private static void assertOutput(GameTestHelper helper, CookingPotBlockEntity pot, Item expected) {
		ItemStack output = pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
		helper.assertTrue(output.is(expected), "expected " + expected + " in the output slot, got " + output);
	}
}
