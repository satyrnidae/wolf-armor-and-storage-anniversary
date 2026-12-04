// Screen of the wolf menu of an ender chest wolf. The panel is 176 by 222 pixels, the size of a generic_9x6 screen. The
// ender slots are at the bottom, and the place of the 4 by 3 chest is an empty panel in the texture. The art is in
// textures/gui/container/wolf_ender_chest.png. The parts that the plain screen shares are in AbstractWolfScreen.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.world.inventory.WolfEnderMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class WolfEnderScreen extends AbstractWolfScreen<WolfEnderMenu> {
	/** The hotbar ends at y 216. The stats start under it, as they start at y 160 under the hotbar of the plain screen. */
	private static final int HOTBAR_BOTTOM = 198 + 18;

	private static final ScreenLayout LAYOUT = new ScreenLayout(
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/container/wolf_ender_chest.png"), 222, 128, 152, 54,
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button_highlighted"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button_selected"),
		26, 18, 77, 70, WolfEnderMenu.GEAR_START + 1, HOTBAR_BOTTOM - 160);

	public WolfEnderScreen(WolfEnderMenu menu, Inventory inventory, Component title, int wolfId) {
		super(menu, inventory, title, wolfId, LAYOUT);
	}

	@Override
	protected void extractChestArea(GuiGraphicsExtractor graphics, int left, int top) {
		// An ender wolf has no slots here, so the screen shows the empty outline of the chest area.
		this.emptyChestArea(graphics, left, top);
	}
}
