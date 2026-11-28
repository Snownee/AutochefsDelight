package snownee.autochefsdelight.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

public class CommonProxy {
	public static ItemStack getRecipeRemainder(ItemStack stack) {
		ItemStackTemplate remainder = stack.getCraftingRemainder();
		return remainder == null ? ItemStack.EMPTY : remainder.create();
	}
}
