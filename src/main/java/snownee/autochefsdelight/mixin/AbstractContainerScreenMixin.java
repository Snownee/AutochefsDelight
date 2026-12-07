package snownee.autochefsdelight.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import snownee.autochefsdelight.client.PreviewSlotOverlay;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
	@Inject(method = "renderSlot", at = @At("TAIL"))
	private void autochef$renderPreviewBackground(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
		PreviewSlotOverlay.render(graphics, (AbstractContainerScreen<?>) (Object) this, slot);
	}
}
