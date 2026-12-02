// Storage of one wolf. The wolf owns it. The chest menu is a window onto it, so nothing else holds a copy.
// The wolf sits while at least one player has the menu open.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;

public class WolfInventory extends SimpleContainer {
	/** Slots of the chest. The vanilla chest menu generic_9x1 shows exactly this many. */
	public static final int SIZE = 9;
	/** Squared distance in blocks at which the menu closes. */
	private static final double MAX_DISTANCE_SQR = 8.0 * 8.0;

	private final Wolf wolf;
	private int openers;
	private boolean sittingBefore;

	public WolfInventory(Wolf wolf) {
		super(SIZE);
		this.wolf = wolf;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.wolf.isAlive() && this.wolf.distanceToSqr(player) <= MAX_DISTANCE_SQR;
	}

	public boolean isOpen() {
		return this.openers > 0;
	}

	@Override
	public void startOpen(ContainerUser user) {
		if (this.openers++ == 0) {
			// The menu must show the real weapon, not the food of a meal.
			WolfAutoEat.cancel(this.wolf);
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
