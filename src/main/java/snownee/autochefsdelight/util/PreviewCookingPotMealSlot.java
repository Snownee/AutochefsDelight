package snownee.autochefsdelight.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

/**
 * Wraps the cooking pot's meal slot so the GUI can show the meal that is currently being cooked.
 * The real inventory slot is never filled with the preview: on the server the wrapped slot is
 * returned normally and the preview is only sent through the regular menu synchronization.
 */
public class PreviewCookingPotMealSlot extends Slot {
	private final Slot wrapped;
	private final CookingPotBlockEntity pot;
	private ItemStack lastSynced = ItemStack.EMPTY;

	public PreviewCookingPotMealSlot(Slot wrapped, CookingPotBlockEntity pot) {
		super(wrapped.container, wrapped.getContainerSlot(), wrapped.x, wrapped.y);
		this.wrapped = wrapped;
		this.pot = pot;
		this.index = wrapped.index;
	}

	@Override
	public ItemStack getItem() {
		ItemStack stack = wrapped.getItem();
		if (!stack.isEmpty()) {
			return stack;
		}
		Level level = pot.getLevel();
		if (level != null && level.isClientSide()) {
			// The client-side inventory is reloaded by unrelated block entity updates. Keep showing
			// the last stack that was actually synchronized through the menu.
			return lastSynced;
		}
		return ((CookingPotDuck) pot).autochef$getPreview();
	}

	@Override
	public void set(ItemStack itemStack) {
		wrapped.set(itemStack);
		lastSynced = itemStack.isEmpty() ? ItemStack.EMPTY : itemStack.copy();
	}

	@Override
	public void setChanged() {
		wrapped.setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return wrapped.getMaxStackSize();
	}

	@Override
	public ItemStack remove(int amount) {
		return wrapped.remove(amount);
	}

	@Override
	public boolean mayPlace(ItemStack itemStack) {
		return wrapped.mayPlace(itemStack);
	}

	@Override
	public boolean mayPickup(Player player) {
		return wrapped.mayPickup(player);
	}
}
