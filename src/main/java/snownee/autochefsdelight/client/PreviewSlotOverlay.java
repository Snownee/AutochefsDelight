package snownee.autochefsdelight.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import snownee.autochefsdelight.AutochefsDelight;
import vectorwing.farmersdelight.client.gui.CookingPotScreen;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;

public final class PreviewSlotOverlay {
	private static final Identifier POT_GUI = Identifier.fromNamespaceAndPath("farmersdelight", "textures/gui/cooking_pot.png");
	private static final int SLOT_SIZE = 18;
	private static final int SLOT_TEXTURE_SIZE = 256;
	private static final int OVERLAY_COLOR = 0x80FFFFFF;

	private PreviewSlotOverlay() {
	}

	public static void render(GuiGraphicsExtractor gui, AbstractContainerScreen<?> screen, Slot slot) {
		if (!(screen instanceof CookingPotScreen) || slot.index != CookingPotMenu.INDEX_MEAL) {
			return;
		}
		ItemStack stack = slot.getItem();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !data.copyTag().getBooleanOr(AutochefsDelight.PREVIEW_TAG, false)) {
			return;
		}
		int x = slot.x - 1;
		int y = slot.y - 1;
		gui.blit(RenderPipelines.GUI_TEXTURED, POT_GUI,
				x, y,
				x, y,
				SLOT_SIZE, SLOT_SIZE,
				SLOT_TEXTURE_SIZE, SLOT_TEXTURE_SIZE,
				OVERLAY_COLOR);
	}
}
