// Mod state of one wolf: the chest flag, the chest inventory, and stacks that wait to drop after a data migration.
// The weapon is not here. It is the real main hand item of the wolf.
package dev.satyrn.wolfarmor.storage;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfData {
	public final WolfInventory inventory;
	public boolean chest;
	/** Stacks that did not fit after a migration. The wolf drops them on its next tick on a server. */
	public final List<ItemStack> overflow = new ArrayList<>();

	public WolfData(Wolf wolf) {
		this.inventory = new WolfInventory(wolf);
	}
}
