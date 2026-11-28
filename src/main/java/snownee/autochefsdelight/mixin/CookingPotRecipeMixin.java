package snownee.autochefsdelight.mixin;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.google.common.collect.Lists;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import snownee.autochefsdelight.util.DummyRecipeInput;
import snownee.autochefsdelight.util.RecipeMatcher;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

@Mixin(CookingPotRecipe.class)
public abstract class CookingPotRecipeMixin {

	@Shadow
	@Final
	private List<Ingredient> inputItems;

	@Inject(
			method = "matches(Lvectorwing/farmersdelight/refabricated/inventory/RecipeWrapper;Lnet/minecraft/world/level/Level;)Z",
			at = @At("HEAD"),
			cancellable = true)
	private void autochef$matches(RecipeWrapper inv, Level level, CallbackInfoReturnable<Boolean> ci) {
		List<ItemStack> inputs;
		int[] amount;
		int[] inputIndexes;
		if (inv instanceof DummyRecipeInput ctx) {
			if (ctx.itemCount < inputItems.size()) {
				ci.setReturnValue(false);
				return;
			}
			inputs = ctx.filteredInputs;
			amount = ctx.amount;
			inputIndexes = ctx.inputIndexes;
		} else {
			inputs = Lists.newArrayListWithExpectedSize(CookingPotRecipe.INPUT_SLOTS);
			int itemCount = 0;
			for (int slotOffset = 0; slotOffset < CookingPotRecipe.INPUT_SLOTS; ++slotOffset) {
				ItemStack itemStack = inv.getItem(slotOffset);
				if (!itemStack.isEmpty()) {
					inputs.add(itemStack);
					itemCount += itemStack.getCount();
				}
			}
			if (itemCount < inputItems.size()) {
				ci.setReturnValue(false);
				return;
			}
			amount = new int[inputs.size()];
			for (int i = 0; i < amount.length; i++) {
				amount[i] = inputs.get(i).getCount();
			}
			inputIndexes = IntStream.range(0, CookingPotRecipe.INPUT_SLOTS)
					.filter(slot -> !inv.getItem(slot).isEmpty())
					.toArray();
		}
		Optional<RecipeMatcher<ItemStack>> match = RecipeMatcher.findMatches(inputs, inputItems, amount, inputIndexes);
		if (inv instanceof DummyRecipeInput ctx) {
			ctx.matchSetter.accept(match.orElse(null));
		}
		ci.setReturnValue(match.isPresent());
	}
}
