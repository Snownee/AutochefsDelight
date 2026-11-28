package snownee.autochefsdelight.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import vectorwing.farmersdelight.refabricated.inventory.ItemHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

@Mixin(RecipeWrapper.class)
public interface RecipeWrapperAccess {
	@Accessor("handler")
	ItemHandler autochef$handler();
}
