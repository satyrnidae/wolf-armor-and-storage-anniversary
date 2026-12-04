// The wolf as a plain container for the generic_9x3 menu of a client without the mod. PlainLayout says what each of the
// 27 slots is. The view reads the state of the wolf each time, so a chest that appears or goes shows at the next
// broadcast of the menu. A slot that is not usable returns a placeholder.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGearContainer;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Cell;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Kind;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PlainWolfView implements Container {
	private final Wolf wolf;
	private final WolfGearContainer gear;

	public PlainWolfView(Wolf wolf) {
		this.wolf = wolf;
		this.gear = new WolfGearContainer(wolf);
	}

	private WolfData data() {
		return WolfStorage.of(this.wolf);
	}

	/** True if the slot shows a placeholder now. The slot takes and gives no item. */
	boolean isPlaceholder(int slot) {
		Cell cell = PlainLayout.cell(slot);
		return cell.kind() == Kind.BLANK || cell.kind() == Kind.CHEST && !this.data().chest;
	}

	@Override
	public int getContainerSize() {
		return PlainLayout.SLOTS;
	}

	@Override
	public boolean isEmpty() {
		return this.gear.isEmpty() && this.data().inventory.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		Cell cell = PlainLayout.cell(slot);
		return switch (cell.kind()) {
			case GEAR -> this.gear.getItem(cell.index());
			// The chest item is only a picture of the chest of the wolf.
			case INDICATOR -> this.data().chest ? new ItemStack(Items.CHEST) : ItemStack.EMPTY;
			case CHEST -> this.data().chest ? this.data().inventory.getItem(cell.index()) : Placeholders.of(cell.texture());
			case BLANK -> Placeholders.of(cell.texture());
		};
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			return this.gear.removeItem(cell.index(), count);
		}
		return cell.kind() == Kind.CHEST && this.data().chest
			? this.data().inventory.removeItem(cell.index(), count) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			return this.gear.removeItemNoUpdate(cell.index());
		}
		return cell.kind() == Kind.CHEST && this.data().chest
			? this.data().inventory.removeItemNoUpdate(cell.index()) : ItemStack.EMPTY;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			this.gear.setItem(cell.index(), stack);
		} else if (cell.kind() == Kind.CHEST && this.data().chest) {
			this.data().inventory.setItem(cell.index(), stack);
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
