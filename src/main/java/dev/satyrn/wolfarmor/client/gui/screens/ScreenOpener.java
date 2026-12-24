// Opens the wolf screen in place of the plain chest screen. The open-GUI payload names the container id. When the next
// open-screen packet has that id, the client builds the wolf menu and screen itself, the way MenuScreens.create does.
package dev.satyrn.wolfarmor.client.gui.screens;

import dev.satyrn.wolfarmor.client.gui.screens.inventory.WolfEnderScreen;
import dev.satyrn.wolfarmor.client.gui.screens.inventory.WolfScreen;
import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.inventory.WolfEnderMenu;
import dev.satyrn.wolfarmor.world.inventory.WolfMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;

public final class ScreenOpener {
	private static int pendingContainerId = -1;
	private static int pendingWolfId = -1;

	private ScreenOpener() {
	}

	private static int pendingFood = -1;
	private static int pendingAbsorption;
	private static int pendingChestVariant;

	private static SimpleContainerData clientStats(int food, int absorption) {
		SimpleContainerData stats = new SimpleContainerData(3);
		stats.set(0, food);
		stats.set(1, 0);
		stats.set(2, absorption);
		return stats;
	}

	public static void expect(int containerId, int wolfId, int food, int absorption, int chestVariant) {
		pendingChestVariant = chestVariant;
		pendingFood = food;
		pendingAbsorption = absorption;
		pendingContainerId = containerId;
		pendingWolfId = wolfId;
	}

	/** Called when the client leaves a world, so a pending id does not match a screen of the next world. */
	public static void clear() {
		pendingContainerId = -1;
		pendingWolfId = -1;
	}

	/** True if this open-screen packet is for the wolf screen. It opens the screen and the caller cancels the packet. */
	public static boolean tryOpen(Minecraft minecraft, int containerId, MenuType<?> type, Component title) {
		boolean ender = ChestVariant.fromCode(pendingChestVariant).hasLargeMenu();
		if (containerId != pendingContainerId || minecraft.player == null
			|| type != (ender ? MenuType.GENERIC_9x6 : MenuType.GENERIC_9x1)) {
			return false;
		}
		pendingContainerId = -1;
		int wolfId = pendingWolfId;
		Inventory inventory = minecraft.player.getInventory();
		if (ender) {
			WolfEnderMenu menu = new WolfEnderMenu(type, containerId, inventory,
				new SimpleContainer(WolfEnderMenu.ENDER_SLOTS), new SimpleContainer(WolfMenu.GEAR_SLOTS),
				clientStats(pendingFood, pendingAbsorption));
			minecraft.player.containerMenu = menu;
			minecraft.gui.setScreen(new WolfEnderScreen(menu, inventory, title, wolfId));
			return true;
		}
		WolfMenu menu = new WolfMenu(type, containerId, inventory,
			new SimpleContainer(WolfMenu.CHEST_SLOTS), new SimpleContainer(WolfMenu.GEAR_SLOTS),
			() -> ClientChestStore.has(wolfId), clientStats(pendingFood, pendingAbsorption));
		minecraft.player.containerMenu = menu;
		minecraft.gui.setScreen(new WolfScreen(menu, inventory, title, wolfId));
		return true;
	}
}
