// Opens the chest of a wolf for a player. A player without the mod gets the plain chest menu generic_9x1.
// The wolf name is the title. The menu is created per player, so a player with the mod can get a custom menu.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

public final class WolfChest {
	private WolfChest() {
	}

	public static void open(ServerPlayer player, Wolf wolf) {
		WolfInventory inventory = WolfStorage.of(wolf).inventory;
		player.openMenu(new SimpleMenuProvider(
			(containerId, playerInventory, ignored) ->
				new ChestMenu(MenuType.GENERIC_9x1, containerId, playerInventory, inventory, 1),
			wolf.getDisplayName()));
	}
}
