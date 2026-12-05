// Rules of the gear slots of a wolf. The menu of a client with the mod and the plain menu use the same rules. The class
// has no game state.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfActions;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGear;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

public final class WolfGearRules {
	private WolfGearRules() {
	}

	/**
	 * True if the stack is in the tag wolfarmor:valid_main_hand_items. The tag holds axes, swords, spears, tridents and
	 * wolf food. A data pack may add more. A bow and a crossbow never fit. They live in the chest, where the rider of
	 * Mangudai uses them.
	 */
	public static boolean fitsMainHand(ItemStack stack) {
		return fitsMainHand(WolfGear.isLauncher(stack), stack.is(WolfActions.VALID_MAIN_HAND_ITEMS));
	}

	/** The main hand rule on plain flags. */
	static boolean fitsMainHand(boolean launcher, boolean inTag) {
		return !launcher && inTag;
	}

	/** True if the stack is food of a wolf. A shift click does not move it to the mouth slot. */
	public static boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.WOLF_FOOD) || stack.has(DataComponents.FOOD);
	}

	/** True if the stack is a totem or a shield, found by component. A modded item with the component also fits. */
	public static boolean fitsOffhand(ItemStack stack) {
		return !WolfGear.isLauncher(stack) && (WolfGear.isBackItem(stack) || stack.has(DataComponents.DEATH_PROTECTION));
	}
}
