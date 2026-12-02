// Storage of one wolf. The wolf owns it. The chest menu is a window onto it, so nothing else holds a copy.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.world.SimpleContainer;

public class WolfInventory extends SimpleContainer {
	/** Slots of the chest. The vanilla chest menu generic_9x1 shows exactly this many. */
	public static final int SIZE = 9;

	public WolfInventory() {
		super(SIZE);
	}
}
