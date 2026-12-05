// The ender inventory of the owner, as a container for the menu of an ender chest wolf. The slots are the slots of the
// player container, so the wolf never holds an item. The view does not call stillValid of the player container, because
// that call checks an ender chest block. The view does not mark an active chest, so no lid animation plays.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class WolfEnderView implements Container {
	public static final int SIZE = 27;

	private final Container delegate;
	private final Container sitting;
	private final Predicate<Player> valid;

	/** Squared distance in blocks at which the menu closes. */
	private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

	/** The view of the ender inventory of the player, for a menu of this wolf. The player must own the wolf. */
	public static WolfEnderView of(Wolf wolf, Player player) {
		return new WolfEnderView(player.getEnderChestInventory(), WolfStorage.of(wolf).inventory,
			viewer -> wolf.isAlive() && wolf.isOwnedBy(viewer) && wolf.distanceToSqr(viewer) <= MAX_DISTANCE_SQR);
	}

	/**
	 * The delegate is the ender container of the owner. The sitting container counts the open menus of the wolf, so the
	 * wolf sits while a menu is open. The valid test says if the player may keep the menu open.
	 */
	public WolfEnderView(Container delegate, Container sitting, Predicate<Player> valid) {
		this.delegate = delegate;
		this.sitting = sitting;
		this.valid = valid;
	}

	/** True if this view counts its open menus on the inventory of the wolf. The server uses it to match a menu. */
	public boolean viewsWolf(Container wolfInventory) {
		return this.sitting == wolfInventory;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	public boolean isEmpty() {
		return this.delegate.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return this.delegate.getItem(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		return this.delegate.removeItem(slot, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return this.delegate.removeItemNoUpdate(slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.delegate.setItem(slot, stack);
	}

	@Override
	public int getMaxStackSize() {
		return this.delegate.getMaxStackSize();
	}

	@Override
	public void setChanged() {
		this.delegate.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return this.valid.test(player);
	}

	@Override
	public void startOpen(ContainerUser user) {
		this.sitting.startOpen(user);
	}

	@Override
	public void stopOpen(ContainerUser user) {
		this.sitting.stopOpen(user);
	}

	@Override
	public void clearContent() {
		this.delegate.clearContent();
	}
}
