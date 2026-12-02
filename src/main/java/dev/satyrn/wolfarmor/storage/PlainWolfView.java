// The wolf as a plain container for the generic_9x1 or generic_9x2 menu of a client without the mod. The slots are: 0 body
// armor, 1 main hand, 2 off hand, 3 the chest of the wolf. With 2 rows, slots 4 to 15 are the 12 chest slots and slots 16
// and 17 are not used. With 1 row, slots 4 to 8 are not used.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PlainWolfView implements Container {
	public static final int CHEST_INDICATOR = 3;

	private final Wolf wolf;
	private final WolfGearContainer gear;
	private final int rows;

	public PlainWolfView(Wolf wolf, int rows) {
		this.wolf = wolf;
		this.gear = new WolfGearContainer(wolf);
		this.rows = rows;
	}

	private WolfData data() {
		return WolfStorage.of(this.wolf);
	}

	/** The chest slot of a view slot, or -1 if the view slot is not a chest slot. */
	int chestSlot(int slot) {
		return this.rows >= 2 && slot >= 4 && slot <= 15 ? slot - 4 : -1;
	}

	@Override
	public int getContainerSize() {
		return this.rows * 9;
	}

	@Override
	public boolean isEmpty() {
		return this.gear.isEmpty() && this.data().inventory.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		if (slot < 3) {
			return this.gear.getItem(slot);
		}
		if (slot == CHEST_INDICATOR) {
			// The chest item is only a picture of the chest of the wolf.
			return this.data().chest ? new ItemStack(Items.CHEST) : ItemStack.EMPTY;
		}
		int chest = this.chestSlot(slot);
		return chest >= 0 ? this.data().inventory.getItem(chest) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		if (slot < 3) {
			return this.gear.removeItem(slot, count);
		}
		int chest = this.chestSlot(slot);
		return chest >= 0 ? this.data().inventory.removeItem(chest, count) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		if (slot < 3) {
			return this.gear.removeItemNoUpdate(slot);
		}
		int chest = this.chestSlot(slot);
		return chest >= 0 ? this.data().inventory.removeItemNoUpdate(chest) : ItemStack.EMPTY;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < 3) {
			this.gear.setItem(slot, stack);
			return;
		}
		int chest = this.chestSlot(slot);
		if (chest >= 0) {
			this.data().inventory.setItem(chest, stack);
		}
	}

	@Override
	public void setChanged() {
		this.data().inventory.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return this.data().inventory.stillValid(player);
	}

	@Override
	public void startOpen(ContainerUser user) {
		this.data().inventory.startOpen(user);
	}

	@Override
	public void stopOpen(ContainerUser user) {
		this.data().inventory.stopOpen(user);
	}

	@Override
	public void clearContent() {
	}
}
