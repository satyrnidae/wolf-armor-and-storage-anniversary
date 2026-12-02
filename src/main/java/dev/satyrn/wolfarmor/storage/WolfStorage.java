// Duck interface that the Wolf mixin implements. Code outside the mixin reads the storage of a wolf through it.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public interface WolfStorage {
	/** The inventory of the wolf. It is created on first use. */
	WolfInventory wolfarmor$inventory();

	static WolfInventory of(Wolf wolf) {
		return ((WolfStorage) wolf).wolfarmor$inventory();
	}

	/** Drops every stack of the wolf inventory at the wolf and empties the inventory. */
	static void dropAll(Wolf wolf, ServerLevel level) {
		WolfInventory inventory = of(wolf);
		for (ItemStack stack : inventory.getItems()) {
			if (!stack.isEmpty()) {
				wolf.spawnAtLocation(level, stack.copy());
			}
		}
		inventory.getItems().clear();
	}
}
