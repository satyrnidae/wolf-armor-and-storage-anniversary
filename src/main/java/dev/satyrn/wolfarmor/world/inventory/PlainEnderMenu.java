// The plain menu of a wolf with an ender chest, for a client without the mod. The menu is generic_9x6. The first 3 rows
// are the plain wolf menu, with placeholders in place of the chest slots. The last 3 rows are the ender inventory of
// the owner. PlainLayout says what each slot is. The class shares the slot rules with PlainWolfMenu.
package dev.satyrn.wolfarmor.world.inventory;

import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public final class PlainEnderMenu extends PlainWolfMenu {
	public PlainEnderMenu(int containerId, Inventory inventory, Wolf wolf) {
		super(MenuType.GENERIC_9x6, 6, containerId, inventory, wolf,
			new PlainWolfView(wolf, WolfEnderView.of(wolf, inventory.player)));
	}
}
