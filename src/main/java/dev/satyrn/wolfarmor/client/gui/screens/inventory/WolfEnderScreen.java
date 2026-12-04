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
	private static final ScreenLayout LAYOUT = new ScreenLayout(
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/gui/container/wolf_ender_chest.png"), 222, 128, 152, 54,
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button_highlighted"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/ender_chest_button_selected"),
		26, 18, 77, 70, WolfEnderMenu.GEAR_START + 1, 222 - 169);

	public WolfEnderScreen(WolfEnderMenu menu, Inventory inventory, Component title, int wolfId) {
		super(menu, inventory, title, wolfId, LAYOUT);
	}

	@Override
	protected void extractChestArea(GuiGraphicsExtractor graphics, int left, int top) {
		// The empty panel at 80, 17 is part of the texture. An ender wolf has no slots there.
	}
}
