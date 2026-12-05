// Screen of the wolf menu. It draws the wolf texture of the mod. That includes the background, the wolf view, the gear
// slots and the remove chest button. It draws the 4 by 3 chest or the empty chest tiles. The art is in
// textures/gui/container/wolf.png and the sprites are in textures/gui/sprites/container. The ender screen shares
// parts of this class in AbstractWolfScreen.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import dev.satyrn.wolfarmor.world.inventory.WolfMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class WolfScreen extends AbstractWolfScreen<WolfMenu> {
	private static final ScreenLayout LAYOUT = new ScreenLayout(WOLF_TEXTURE, 169, 73, 152, 54,
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button_highlighted"),
		Identifier.fromNamespaceAndPath("wolfarmor", "container/wolf/chest_button_selected"),
		26, 18, 80, 72, WolfMenu.GEAR_START + WolfMenu.GEAR_WEAPON, 0);

	public WolfScreen(WolfMenu menu, Inventory inventory, Component title, int wolfId) {
		super(menu, inventory, title, wolfId, LAYOUT);
	}

	@Override
	protected void extractChestArea(GuiGraphicsExtractor graphics, int left, int top) {
		if (this.hasChest()) {
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 4; col++) {
					this.slotFrame(graphics, left + 79 + col * 18, top + 17 + row * 18);
				}
			}
		} else {
			this.emptyChestArea(graphics, left, top);
		}
	}
}
