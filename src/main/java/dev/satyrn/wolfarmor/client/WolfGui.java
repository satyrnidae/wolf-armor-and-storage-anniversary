// Opens the wolf screen in place of the plain chest screen. The open-GUI payload names the container id. When the next
// open-screen packet has that id, the client builds the wolf menu and screen itself, the way MenuScreens.create does.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.menu.WolfMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.MenuType;

public final class WolfGui {
	private static int pendingContainerId = -1;
	private static int pendingWolfId = -1;

	private WolfGui() {
	}

	private static SimpleContainerData clientStats() {
		SimpleContainerData stats = new SimpleContainerData(1);
		stats.set(0, -1);
		return stats;
	}

	public static void expect(int containerId, int wolfId) {
		pendingContainerId = containerId;
		pendingWolfId = wolfId;
	}

	/** True if this open-screen packet is for the wolf screen. It opens the screen and the caller cancels the packet. */
	public static boolean tryOpen(Minecraft minecraft, int containerId, MenuType<?> type, Component title) {
		if (containerId != pendingContainerId || minecraft.player == null) {
			return false;
		}
		pendingContainerId = -1;
		int wolfId = pendingWolfId;
		WolfMenu menu = new WolfMenu(type, containerId, minecraft.player.getInventory(),
			new SimpleContainer(WolfMenu.CHEST_SLOTS), new SimpleContainer(WolfMenu.GEAR_SLOTS),
			() -> ClientChestStore.has(wolfId), clientStats());
		WolfScreen screen = new WolfScreen(menu, minecraft.player.getInventory(), title, wolfId);
		minecraft.player.containerMenu = menu;
		minecraft.gui.setScreen(screen);
		return true;
	}
}
