package snownee.autochefsdelight.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import snownee.autochefsdelight.util.PreviewCookingPotMealSlot;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;

@Mixin(CookingPotMenu.class)
public class CookingPotMenuMixin {
	@Inject(
			method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lvectorwing/farmersdelight/common/block/entity/CookingPotBlockEntity;Lnet/minecraft/world/inventory/ContainerData;)V",
			at = @At("TAIL"))
	private void autochef$wrapMealSlot(
			int windowId, Inventory playerInventory, CookingPotBlockEntity blockEntity, ContainerData data, CallbackInfo ci) {
		CookingPotMenu menu = (CookingPotMenu) (Object) this;
		int mealIndex = CookingPotBlockEntity.MEAL_DISPLAY_SLOT;
		Slot original = menu.getSlot(mealIndex);
		menu.slots.set(mealIndex, new PreviewCookingPotMealSlot(original, blockEntity));
	}
}
