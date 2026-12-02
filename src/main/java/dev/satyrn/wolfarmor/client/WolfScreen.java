// Screen of the wolf menu. It reuses the vanilla chest background with two rows, one for the chest and one for the gear.
// The art is a stand-in. The 1.12 mod gui texture replaces it later.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.menu.WolfMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class WolfScreen extends AbstractContainerScreen<WolfMenu> {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final int ROWS = 2;

	public WolfScreen(WolfMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 114 + ROWS * 18);
		this.inventoryLabelY = this.imageHeight - 94;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int left = (this.width - this.imageWidth) / 2;
		int top = (this.height - this.imageHeight) / 2;
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F, this.imageWidth,
			ROWS * 18 + 17, 256, 256);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top + ROWS * 18 + 17, 0.0F, 126.0F,
			this.imageWidth, 96, 256, 256);
	}
}
