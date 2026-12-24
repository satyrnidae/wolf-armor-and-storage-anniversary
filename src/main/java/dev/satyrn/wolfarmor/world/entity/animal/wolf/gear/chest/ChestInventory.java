// Storage of one wolf. The wolf owns it. The chest menu is a window onto it, so nothing else holds a copy.
// The wolf sits while at least one player has the menu open.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.AutoEat;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;

public class ChestInventory extends SimpleContainer {
	/** Slots of the plain chest. The slots have numbers row by row, 4 for each row. */
	public static final int SIZE = 12;
	/** Slots of the copper chest. */
	public static final int COPPER_SIZE = 27;
	/** The most slots that a saved chest may have. */
	public static final int MAX_SIZE = COPPER_SIZE;
	/** Squared distance in blocks at which the menu closes. */
	private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

	private final Wolf wolf;
	private int openers;
	private boolean sittingBefore;

	public ChestInventory(Wolf wolf, int size) {
		super(size);
		this.wolf = wolf;
	}

	/** The number of slots of the chest of a variant. An ender chest has no wolf container, so it counts as plain. */
	public static int sizeOf(ChestVariant chestVariant) {
		return chestVariant == ChestVariant.COPPER ? COPPER_SIZE : SIZE;
	}

	/** A change of the chest makes the Mangudai rider check its source and its ammo at the next tick. */
	@Override
	public void setChanged() {
		super.setChanged();
		WolfHooks.of(this.wolf).mangudai.dirty = true;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.wolf.isAlive() && this.wolf.isOwnedBy(player) && this.wolf.distanceToSqr(player) <= MAX_DISTANCE_SQR;
	}

	public boolean isOpen() {
		return this.openers > 0;
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (this.openers++ == 0) {
			// The menu must show the real weapon, not the food of a meal.
			AutoEat.cancel(this.wolf);
			this.sittingBefore = this.wolf.isOrderedToSit();
			this.wolf.setOrderedToSit(true);
			this.wolf.setInSittingPose(true);
		}
	}

	@Override
	public void stopOpen(ContainerUser user) {
		if (this.openers > 0 && --this.openers == 0) {
			this.wolf.setOrderedToSit(this.sittingBefore);
			this.wolf.setInSittingPose(this.sittingBefore);
		}
	}
}
