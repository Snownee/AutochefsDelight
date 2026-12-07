package snownee.autochefsdelight.mixin;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import io.github.fabricators_of_create.porting_lib.transfer.item.ItemStackHandlerContainer;
import io.github.fabricators_of_create.porting_lib.transfer.item.RecipeWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import snownee.autochefsdelight.AutochefsDelight;
import snownee.autochefsdelight.util.CommonProxy;
import snownee.autochefsdelight.util.CookingPotDuck;
import snownee.autochefsdelight.util.DummyRecipeContext;
import snownee.autochefsdelight.util.RecipeMatcher;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

@Mixin(CookingPotBlockEntity.class)
public abstract class CookingPotBlockEntityMixin implements CookingPotDuck {

	@Shadow(remap = false)
	protected abstract void ejectIngredientRemainder(ItemStack remainderStack);

	@Shadow(remap = false)
	@Final
	public static Map<Item, Item> INGREDIENT_REMAINDER_OVERRIDES;
	@Shadow(remap = false)
	private boolean checkNewRecipe;
	@Shadow(remap = false)
	private ResourceLocation lastRecipeID;
	@Shadow(remap = false)
	private int cookTime;
	@Shadow(remap = false)
	@Final
	private ItemStackHandlerContainer inventory;
	@Unique
	@Nullable
	private RecipeMatcher<ItemStack> lastRecipeMatch;
	@Unique
	private ItemStack autochef$preview = ItemStack.EMPTY;

	@Inject(method = "cookingTick", at = @At("HEAD"), remap = false)
	private static void autochef$resetPreview(
			Level level, BlockPos pos, BlockState state, CookingPotBlockEntity cookingPot, CallbackInfo ci) {
		((CookingPotBlockEntityMixin) (Object) cookingPot).autochef$preview = ItemStack.EMPTY;
	}

	@Inject(
			method = "cookingTick", at = @At(
			value = "INVOKE",
			target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;processCooking(Lvectorwing/farmersdelight/common/crafting/CookingPotRecipe;Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;)Z",
			remap = true), remap = false)
	private static void autochef$refreshPreview(
			Level level,
			BlockPos pos,
			BlockState state,
			CookingPotBlockEntity cookingPot,
			CallbackInfo ci,
			@Local(ordinal = 0) Optional<CookingPotRecipe> recipe) {
		((CookingPotBlockEntityMixin) (Object) cookingPot).autochef$updatePreview(recipe.orElseThrow(), level);
	}

	@Inject(method = "processCooking", at = @At("HEAD"), remap = false)
	private void autochef$clearPreviewOnFinish(
			CookingPotRecipe recipe, CookingPotBlockEntity cookingPot, CallbackInfoReturnable<Boolean> cir) {
		if (cookTime + 1 >= recipe.getCookTime()) {
			autochef$preview = ItemStack.EMPTY;
		}
	}

	@Unique
	private void autochef$updatePreview(CookingPotRecipe recipe, Level level) {
		if (!((CookingPotBlockEntity) (Object) this).getMeal().isEmpty()) {
			autochef$preview = ItemStack.EMPTY;
			return;
		}
		ItemStack preview = recipe.getResultItem(level.registryAccess()).copy();
		preview.getOrCreateTag().putBoolean(AutochefsDelight.PREVIEW_TAG, true);
		autochef$preview = preview;
	}

	@Override
	public ItemStack autochef$getPreview() {
		return autochef$preview;
	}

	@Inject(method = "getMatchingRecipe", at = @At("HEAD"), remap = false)
	private void getMatchingRecipe(
			RecipeWrapper inventory,
			CallbackInfoReturnable<Optional<CookingPotRecipe>> ci,
			@Local(argsOnly = true) LocalRef<RecipeWrapper> inventoryRef) {
		if (checkNewRecipe) {
			lastRecipeID = null;
		}
		inventoryRef.set(new DummyRecipeContext(((RecipeWrapperAccess) inventory).getHandler(), this::setRecipeMatch));
	}

	@WrapOperation(
			method = "getMatchingRecipe", at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
			remap = true), remap = false)
	private Optional<CookingPotRecipe> getMatchingRecipe(
			RecipeManager instance,
			RecipeType<CookingPotRecipe> recipeType,
			Container ctx,
			Level level,
			Operation<Optional<CookingPotRecipe>> original,
			@Local(argsOnly = true) RecipeWrapper recipeWrapper) {
		for (CookingPotRecipe recipe : AutochefsDelight.getCookingPotRecipesForContainer(
				inventory.getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT))) {
			if (recipe.matches(recipeWrapper, level)) {
				return Optional.of(recipe);
			}
		}
		return Optional.empty();
	}

	@Inject(
			method = "processCooking", at = @At(
			value = "INVOKE",
			target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;setRecipeUsed(Lnet/minecraft/world/item/crafting/Recipe;)V",
			shift = At.Shift.AFTER,
			remap = true), cancellable = true, remap = false)
	private void processCooking(CookingPotRecipe recipe, CookingPotBlockEntity self, CallbackInfoReturnable<Boolean> ci) {
		Level level = Objects.requireNonNull(self.getLevel());
		if (lastRecipeMatch == null) {
			recipe.matches(new DummyRecipeContext(self.getInventory(), this::setRecipeMatch), level);
			if (lastRecipeMatch == null) {
				return;
			}
		}
		for (int i = 0; i < lastRecipeMatch.inputUsed.length; i++) {
			int used = lastRecipeMatch.inputUsed[i];
			if (used == 0) {
				continue;
			}
			ItemStack stack = lastRecipeMatch.inputs.get(i);
			ItemStack remainder = CommonProxy.getRecipeRemainder(stack);
			if (!remainder.isEmpty()) {
				if (ItemStack.isSameItemSameTags(remainder, stack)) {
					continue;
				} else {
					ejectIngredientRemainder(remainder);
				}
			} else {
				Item remainderItem = INGREDIENT_REMAINDER_OVERRIDES.get(stack.getItem());
				if (remainderItem != null) {
					ejectIngredientRemainder(remainderItem.getDefaultInstance());
				}
			}
			stack.shrink(used);
		}
		lastRecipeMatch = null;
		self.getInventory().setChanged();
		ci.setReturnValue(true);
	}

	@Unique
	public void setRecipeMatch(@Nullable RecipeMatcher<ItemStack> match) {
		lastRecipeMatch = match;
	}
}
