package snownee.autochefsdelight.mixin;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jetbrains.annotations.NotNull;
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

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import snownee.autochefsdelight.AutochefsDelight;
import snownee.autochefsdelight.util.CommonProxy;
import snownee.autochefsdelight.util.CookingPotDuck;
import snownee.autochefsdelight.util.DummyRecipeInput;
import snownee.autochefsdelight.util.RecipeMatcher;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

@Mixin(CookingPotBlockEntity.class)
public abstract class CookingPotBlockEntityMixin implements CookingPotDuck {

	@Shadow(remap = false)
	protected abstract void ejectIngredientRemainder(ItemStack remainderStack);

	@Shadow(remap = false)
	@Final
	public static Map<Item, Item> INGREDIENT_REMAINDER_OVERRIDES;
	@Shadow(remap = false)
	private int cookTime;
	@Shadow(remap = false)
	private int cookTimeTotal;
	@Shadow(remap = false)
	@Final
	private ItemStackHandler inventory;
	@Unique
	@Nullable
	private RecipeMatcher<ItemStack> autochef$lastRecipeMatch;
	@Unique
	private boolean autochef$updateRecipe = true;
	@Unique
	@Nullable
	private ResourceLocation autochef$processingRecipeID;
	@Unique
	private ItemStack autochef$preview = ItemStack.EMPTY;

	@WrapOperation(
			method = "getMatchingRecipe", at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
			remap = true), remap = false)
	private Optional<RecipeHolder<CookingPotRecipe>> getMatchingRecipe(
			RecipeManager.CachedCheck<RecipeWrapper, CookingPotRecipe> instance,
			RecipeInput recipeWrapper,
			Level level,
			Operation<Optional<RecipeHolder<CookingPotRecipe>>> original) {
//		AutochefsDelight.LOGGER.info("getMatchingRecipe");
		recipeWrapper = new DummyRecipeInput(((RecipeWrapperAccess) recipeWrapper).getHandler(), this::autochef$setRecipeMatch);
		ItemStack container = inventory.getStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT);
		for (RecipeHolder<CookingPotRecipe> recipe : AutochefsDelight.getCookingPotRecipesForContainer(container)) {
			if (recipe.value().matches((RecipeWrapper) recipeWrapper, level)) {
				return Optional.of(recipe);
			}
		}
		return Optional.empty();
	}

	@Inject(method = "cookingTick", at = @At("HEAD"), remap = false)
	private static void autochef$resetPreview(
			Level level, BlockPos pos, BlockState state, CookingPotBlockEntity cookingPot, CallbackInfo ci) {
		((CookingPotBlockEntityMixin) (Object) cookingPot).autochef$preview = ItemStack.EMPTY;
	}

	@WrapOperation(
			method = "cookingTick", at = @At(
			value = "INVOKE", target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;hasInput()Z"), remap = false)
	private static boolean doNotFindRecipeIfInventoryUnchanged(@NotNull CookingPotBlockEntity cookingPot, Operation<Boolean> original) {
		CookingPotBlockEntityMixin pot = (CookingPotBlockEntityMixin) (Object) cookingPot;
		boolean bl = (pot.autochef$updateRecipe || pot.autochef$processingRecipeID != null) && original.call(cookingPot);
		pot.autochef$updateRecipe = false;
		return bl;
	}

	@WrapOperation(
			method = "cookingTick",
			at = @At(
					value = "INVOKE",
					target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;getMatchingRecipe(Lvectorwing/farmersdelight/refabricated/inventory/RecipeWrapper;)Ljava/util/Optional;"),
			remap = false)
	private static Optional<RecipeHolder<CookingPotRecipe>> getProcessingRecipe(
			@NotNull CookingPotBlockEntity cookingPot,
			RecipeWrapper recipeWrapper,
			Operation<Optional<RecipeHolder<CookingPotRecipe>>> original) {
		CookingPotBlockEntityMixin pot = (CookingPotBlockEntityMixin) (Object) cookingPot;
		ResourceLocation lastRecipeID = pot.autochef$processingRecipeID;
		if (lastRecipeID == null || pot.cookTime + 1 >= pot.cookTimeTotal) {
			return original.call(cookingPot, recipeWrapper);
		}
		//noinspection unchecked
		return (Optional<RecipeHolder<CookingPotRecipe>>) (Object) Objects.requireNonNull(cookingPot.getLevel()).getRecipeManager().byKey(
				lastRecipeID);
	}

	@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
	@Inject(
			method = "cookingTick", at = @At(
			value = "INVOKE",
			target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;processCooking(Lnet/minecraft/world/item/crafting/RecipeHolder;Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;)Z",
			remap = true), remap = false)
	private static void setProcessingRecipe(
			Level level,
			BlockPos pos,
			BlockState state,
			@NotNull CookingPotBlockEntity cookingPot,
			CallbackInfo ci,
			@Local(ordinal = 0) Optional<RecipeHolder<CookingPotRecipe>> recipe) {
		CookingPotBlockEntityMixin pot = (CookingPotBlockEntityMixin) (Object) cookingPot;
		RecipeHolder<CookingPotRecipe> holder = recipe.orElseThrow();
		pot.autochef$updatePreview(holder, level);
		pot.autochef$processingRecipeID = holder.id();
		pot.autochef$updateRecipe = false;
	}

	@Inject(method = "processCooking", at = @At("HEAD"), remap = false)
	private void autochef$clearPreviewOnFinish(
			RecipeHolder<CookingPotRecipe> recipe, CookingPotBlockEntity cookingPot, CallbackInfoReturnable<Boolean> cir) {
		if (cookTime + 1 >= recipe.value().getCookTime()) {
			autochef$preview = ItemStack.EMPTY;
		}
	}

	@Inject(
			method = "processCooking", at = @At(
			value = "INVOKE",
			target = "Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;setRecipeUsed(Lnet/minecraft/world/item/crafting/RecipeHolder;)V",
			shift = At.Shift.AFTER,
			remap = true), cancellable = true, remap = false)
	private void processCooking(RecipeHolder<CookingPotRecipe> recipe, CookingPotBlockEntity self, CallbackInfoReturnable<Boolean> ci) {
		Level level = Objects.requireNonNull(self.getLevel());
		if (autochef$lastRecipeMatch == null) {
			recipe.value().matches(new DummyRecipeInput(self.getInventory(), this::autochef$setRecipeMatch), level);
			if (autochef$lastRecipeMatch == null) {
				return;
			}
		}
		for (int i = 0; i < autochef$lastRecipeMatch.inputUsed.length; i++) {
			int used = autochef$lastRecipeMatch.inputUsed[i];
			if (used == 0) {
				continue;
			}
			ItemStack stack = autochef$lastRecipeMatch.inputs.get(i);
			ItemStack remainder = CommonProxy.getRecipeRemainder(stack);
			if (!remainder.isEmpty()) {
				if (ItemStack.isSameItemSameComponents(remainder, stack)) {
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
			if (CommonProxy.needInputIndexes()) {
				self.getInventory().setStackInSlot(autochef$lastRecipeMatch.inputIndexes[i], stack);
			}
		}
		autochef$lastRecipeMatch = null;
		ci.setReturnValue(true);
	}

	@Override
	public void autochef$setRecipeMatch(@Nullable RecipeMatcher<ItemStack> match) {
		autochef$lastRecipeMatch = match;
	}

	@Override
	public void autochef$updateRecipe() {
		autochef$updateRecipe = true;
		autochef$processingRecipeID = null;
	}

	@Override
	public ItemStack autochef$getPreview() {
		return autochef$preview;
	}

	@Unique
	private void autochef$updatePreview(RecipeHolder<CookingPotRecipe> recipe, Level level) {
		if (!inventory.getStackInSlot(CookingPotBlockEntity.MEAL_DISPLAY_SLOT).isEmpty()) {
			autochef$preview = ItemStack.EMPTY;
			return;
		}
		ItemStack preview = recipe.value().assemble(new RecipeWrapper(inventory), level.registryAccess());
		CustomData.update(DataComponents.CUSTOM_DATA, preview, tag -> tag.putBoolean(AutochefsDelight.PREVIEW_TAG, true));
		autochef$preview = preview;
	}
}
