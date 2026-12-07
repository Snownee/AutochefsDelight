package snownee.autochefsdelight.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import snownee.autochefsdelight.AutochefsDelight;
import vectorwing.farmersdelight.client.gui.CookingPotScreen;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;

public final class PreviewSlotOverlay {
	private static final ResourceLocation POT_GUI = ResourceLocation.fromNamespaceAndPath("farmersdelight", "textures/gui/cooking_pot.png");
	private static final int SLOT_SIZE = 18;
	private static final float OVERLAY_ALPHA = 0.5F;
	/**
	 * Upper bound of the GUI z range used by slots: items render at z = 150, the vanilla slot highlight at 200.
	 */
	private static final float OVERLAY_Z = 200.0F;

	private PreviewSlotOverlay() {
	}

	public static void render(GuiGraphics gui, AbstractContainerScreen<?> screen, Slot slot) {
		if (!(screen instanceof CookingPotScreen) || slot.index != CookingPotMenu.INDEX_MEAL) {
			return;
		}
		ItemStack stack = slot.getItem();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !data.copyTag().getBoolean(AutochefsDelight.PREVIEW_TAG)) {
			return;
		}
		int x = slot.x - 1;
		int y = slot.y - 1;
		// The slot item is drawn at z = 150 and item rendering leaves depth testing enabled while
		// switching blending off, so draw the overlay above it with depth testing off and blending on.
		// Otherwise it ends up behind the item or covers it opaquely.
		gui.pose().pushPose();
		gui.pose().translate(0.0F, 0.0F, OVERLAY_Z);
		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		gui.setColor(1.0F, 1.0F, 1.0F, OVERLAY_ALPHA);
		gui.blit(POT_GUI, x, y, x, y, SLOT_SIZE, SLOT_SIZE);
		gui.setColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.enableDepthTest();
		gui.pose().popPose();
	}
}
