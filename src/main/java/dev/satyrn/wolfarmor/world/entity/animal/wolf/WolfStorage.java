// Duck interface that the Wolf mixin implements. Code outside the mixin reads the state of a wolf through it.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public interface WolfStorage {
	/** The mod state of the wolf. The code creates it on first use. */
	WolfData wolfarmor$data();

	static WolfData of(Wolf wolf) {
		return ((WolfStorage) wolf).wolfarmor$data();
	}

	/** Drops the overflow of a data migration at the wolf. */
	static void dropOverflow(Wolf wolf, ServerLevel level) {
		WolfData data = of(wolf);
		for (ItemStack stack : data.overflow) {
			wolf.spawnAtLocation(level, stack.copy());
		}
		data.overflow.clear();
	}

	/** Drops every stack of the chest inventory and the overflow at the wolf, and empties both. */
	static void dropAll(Wolf wolf, ServerLevel level) {
		WolfData data = of(wolf);
		for (ItemStack stack : data.inventory.getItems()) {
			if (!stack.isEmpty()) {
				wolf.spawnAtLocation(level, stack.copy());
			}
		}
		for (ItemStack stack : data.overflow) {
			wolf.spawnAtLocation(level, stack.copy());
		}
		data.inventory.getItems().clear();
		data.overflow.clear();
	}
}
