// The positions and the art of a wolf screen. The base class has no number in it, so each screen gives its own layout.
// All positions are in pixels from the top left corner of the panel. The panel is 176 pixels wide in every layout.
package dev.satyrn.wolfarmor.client.gui.screens.inventory;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NullMarked;

/**
 * @param texture the panel texture, a 256 by 256 file with the panel at the top left
 * @param height the height of the panel in pixels
 * @param inventoryLabelY the y position of the label of the player inventory
 * @param buttonX the x position of the remove chest button
 * @param buttonY the y position of the remove chest button
 * @param button the sprite of the button
 * @param buttonHighlighted the sprite of the button under the mouse
 * @param buttonSelected the sprite of the button while it is pressed
 * @param viewLeft the left edge of the wolf view
 * @param viewTop the top edge of the wolf view
 * @param viewRight the right edge of the wolf view
 * @param viewBottom the bottom edge of the wolf view
 * @param weaponSlot the menu slot index of the weapon slot, for the cycling hint
 * @param statsOffset the number of pixels between the panel height of the plain wolf screen and this panel height
 */
@NullMarked
public record ScreenLayout(Identifier texture, int height, int inventoryLabelY, int buttonX, int buttonY,
	Identifier button, Identifier buttonHighlighted, Identifier buttonSelected, int viewLeft, int viewTop,
	int viewRight, int viewBottom, int weaponSlot, int statsOffset) {
	public static final int WIDTH = 176;
}
