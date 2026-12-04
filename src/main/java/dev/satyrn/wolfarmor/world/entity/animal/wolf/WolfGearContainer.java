// The gear of a wolf as a container, for the slots of the wolf menu. Slot 0 is the body armor, slot 1 is the main hand
// and slot 2 is the off hand. It reads and writes the real equipment of the wolf, so the code stores nothing twice.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class WolfGearContainer implements Container {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.BODY, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

	/** A drop chance above 1.0 marks the item as kept. A kept item drops on every death, not only a player kill. */
	public static final float PRESERVED = 2.0F;

	private final Wolf wolf;

	public WolfGearContainer(Wolf wolf) {
		this.wolf = wolf;
	}

	@Override
	public int getContainerSize() {
		return SLOTS.length;
	}

	@Override
	public boolean isEmpty() {
		return this.getItem(0).isEmpty() && this.getItem(1).isEmpty() && this.getItem(2).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.wolf.getItemBySlot(SLOTS[slot]);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack stack = this.getItem(slot);
		if (stack.isEmpty() || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack taken = stack.split(count);
		if (stack.isEmpty()) {
			this.setItem(slot, ItemStack.EMPTY);
		}
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack stack = this.getItem(slot);
		this.setItem(slot, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.wolf.setItemSlot(SLOTS[slot], stack);
		if (SLOTS[slot] != EquipmentSlot.BODY) {
			// a mob drops a held item 8.5% of the time by default, so make sure the item is not lost with the wolf
			this.wolf.setDropChance(SLOTS[slot], PRESERVED);
		}
	}

	@Override
	public void setChanged() {
	}

	@Override
	public boolean stillValid(Player player) {
		return this.wolf.isAlive() && this.wolf.distanceToSqr(player) <= 64.0;
	}

	@Override
	public void clearContent() {
		this.setItem(0, ItemStack.EMPTY);
		this.setItem(1, ItemStack.EMPTY);
		this.setItem(2, ItemStack.EMPTY);
	}
}
