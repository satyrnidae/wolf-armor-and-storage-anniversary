// Opens the chest of a wolf for a player. A player without the mod gets the plain chest menu generic_9x1.
// The wolf name is the title. The menu is created per player, so a player with the mod can get a custom menu.
package dev.satyrn.wolfarmor.storage;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.menu.WolfMenu;
import dev.satyrn.wolfarmor.net.ClientSupport;
import dev.satyrn.wolfarmor.net.OpenWolfGuiPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;

public final class WolfChest {
	private WolfChest() {
	}

	public static void open(ServerPlayer player, Wolf wolf) {
		WolfInventory inventory = WolfStorage.of(wolf).inventory;
		boolean custom = ClientSupport.hasMod(player);
		player.openMenu(new SimpleMenuProvider((containerId, playerInventory, ignored) -> {
			if (!custom) {
				return new ChestMenu(MenuType.GENERIC_9x1, containerId, playerInventory, inventory, 1);
			}
			// The payload goes first on the same connection. The client uses it to replace the plain chest screen.
			ServerPlayNetworking.send(player, new OpenWolfGuiPayload(containerId, wolf.getId()));
			return new WolfMenu(MenuType.GENERIC_9x1, containerId, playerInventory, inventory,
				new WolfGearContainer(wolf), () -> WolfStorage.of(wolf).chest, new ContainerData() {
				@Override
				public int get(int index) {
					return WolfConfig.hunger && wolf.isTame() ? WolfStorage.of(wolf).hunger.level() : -1;
				}

				@Override
				public void set(int index, int value) {
				}

				@Override
				public int getCount() {
					return 1;
				}
			});
		}, wolf.getDisplayName()));
	}
}
