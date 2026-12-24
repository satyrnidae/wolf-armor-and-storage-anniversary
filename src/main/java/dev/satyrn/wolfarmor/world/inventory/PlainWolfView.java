// The wolf as a plain container for a client without the mod. The menu is generic_9x3 with 27 slots, or generic_9x6
// with 54 slots for an ender or a copper chest wolf. PlainLayout says what each slot is. The view reads the state of
// the wolf each time, so a chest that appears or goes shows at the next broadcast of the menu. A slot that is not
// usable returns a placeholder.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.GearContainer;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Cell;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Kind;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class PlainWolfView implements Container {
	private final Wolf wolf;
	private final GearContainer gear;
	/** The storage of an ender chest or a copper chest wolf, or null for a plain chest. */
	private final Container ender;
	/** The container that startOpen opened. The wolf may get a new chest container while the menu is open. */
	private Container opened;

	public PlainWolfView(Wolf wolf) {
		this(wolf, null);
	}

	public PlainWolfView(Wolf wolf, Container ender) {
		this.wolf = wolf;
		this.gear = new GearContainer(wolf);
		this.ender = ender;
	}

	private WolfData data() {
		return WolfHooks.of(this.wolf);
	}

	/** True if the slot shows a placeholder now. The slot takes and gives no item. */
	boolean isPlaceholder(int slot) {
		Cell cell = PlainLayout.cell(slot);
		return cell.kind() == Kind.BLANK || cell.kind() == Kind.CHEST && !this.hasChestSlots();
	}

	/** True if the wolf has a plain chest with its 12 slots in the upper rows. A large menu has none. */
	boolean hasChestSlots() {
		WolfData data = this.data();
		return this.ender == null && data.hasChest() && ChestVariant.of(data) == ChestVariant.PLAIN;
	}

	@Override
	public int getContainerSize() {
		return this.ender == null ? PlainLayout.SLOTS : PlainLayout.SLOTS_ENDER;
	}

	@Override
	public boolean isEmpty() {
		return this.gear.isEmpty() && (this.ender == null ? this.data().inventory().isEmpty() : this.ender.isEmpty());
	}

	@Override
	public ItemStack getItem(int slot) {
		Cell cell = PlainLayout.cell(slot);
		return switch (cell.kind()) {
			case GEAR -> this.gear.getItem(cell.index());
			// The chest item is only a picture of the chest of the wolf.
			case INDICATOR -> !this.data().hasChest() ? ItemStack.EMPTY
				: new ItemStack(ChestVariant.indicator(this.data().chestItem().getItem()));
			case CHEST -> this.hasChestSlots() ? this.data().inventory().getItem(cell.index())
				: Placeholders.of(cell.texture());
			case ENDER -> this.ender.getItem(cell.index());
			case BLANK -> Placeholders.of(cell.texture());
		};
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			return this.gear.removeItem(cell.index(), count);
		}
		if (cell.kind() == Kind.ENDER) {
			return this.ender.removeItem(cell.index(), count);
		}
		return cell.kind() == Kind.CHEST && this.hasChestSlots()
			? this.data().inventory().removeItem(cell.index(), count) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			return this.gear.removeItemNoUpdate(cell.index());
		}
		if (cell.kind() == Kind.ENDER) {
			return this.ender.removeItemNoUpdate(cell.index());
		}
		return cell.kind() == Kind.CHEST && this.hasChestSlots()
			? this.data().inventory().removeItemNoUpdate(cell.index()) : ItemStack.EMPTY;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		Cell cell = PlainLayout.cell(slot);
		if (cell.kind() == Kind.GEAR) {
			this.gear.setItem(cell.index(), stack);
		} else if (cell.kind() == Kind.ENDER) {
			this.ender.setItem(cell.index(), stack);
		} else if (cell.kind() == Kind.CHEST && this.hasChestSlots()) {
			this.data().inventory().setItem(cell.index(), stack);
		}
	}

	@Override
	public void setChanged() {
		this.data().inventory().setChanged();
		if (this.ender != null) {
			this.ender.setChanged();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return (this.ender == null ? this.data().inventory() : this.ender).stillValid(player);
	}

	@Override
	public void startOpen(ContainerUser user) {
		this.opened = this.ender == null ? this.data().inventory() : this.ender;
		this.opened.startOpen(user);
	}

	@Override
	public void stopOpen(ContainerUser user) {
		Container container = this.opened != null ? this.opened
			: this.ender == null ? this.data().inventory() : this.ender;
		container.stopOpen(user);
	}

	@Override
	public void clearContent() {
	}
}
