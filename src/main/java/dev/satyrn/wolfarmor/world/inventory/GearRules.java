// Rules of the gear slots of a wolf. The menu of a client with the mod and the plain menu use the same rules. The class
// has no game state.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

public final class GearRules {
	private GearRules() {
	}

	/**
	 * True if the stack is a bow or a crossbow, or is in the tag wolfarmor:equipment/main_hand. The tag holds axes,
	 * swords, spears, tridents and wolf food. A data pack may add more. The main hand item is the weapon of the rider
	 * of Mangudai.
	 */
	public static boolean fitsMainHand(ItemStack stack) {
		return fitsMainHand(Gear.isLauncher(stack), stack.is(WolfArmorItemTags.MAIN_HAND));
	}

	/** The main hand rule on plain flags. */
	static boolean fitsMainHand(boolean launcher, boolean inTag) {
		return launcher || inTag;
	}

	/** True if the stack is food of a wolf. A shift click does not move it to the mouth slot. */
	public static boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.WOLF_FOOD) || stack.has(DataComponents.FOOD);
	}

	/**
	 * True if the stack is in the tag wolfarmor:equipment/off_hand, which holds charms and shields, or in the tag
	 * wolfarmor:offhand_projectiles, which holds ammo. A totem or a shield that a mod adds also fits, found by component.
	 */
	public static boolean fitsOffhand(ItemStack stack) {
		return fitsOffhand(Gear.isLauncher(stack), stack.is(WolfArmorItemTags.OFF_HAND),
			Gear.isBackItem(stack) || stack.has(DataComponents.DEATH_PROTECTION),
			stack.is(WolfArmorItemTags.OFFHAND_PROJECTILES));
	}

	/** The off hand rule on plain flags, without ammo. */
	static boolean fitsOffhand(boolean launcher, boolean inTag, boolean byComponent) {
		return fitsOffhand(launcher, inTag, byComponent, false);
	}

	/** The off hand rule on plain flags. */
	static boolean fitsOffhand(boolean launcher, boolean inTag, boolean byComponent, boolean ammo) {
		return !launcher && (inTag || byComponent || ammo);
	}

	/** The most items that the off hand slot takes of this stack. Ammo stacks to the item limit. Other items take 1. */
	public static int offhandLimit(ItemStack stack) {
		return offhandLimit(stack.is(WolfArmorItemTags.OFFHAND_PROJECTILES), stack.getMaxStackSize());
	}

	/** The off hand stack limit on plain values. */
	static int offhandLimit(boolean ammo, int itemMax) {
		return ammo ? itemMax : 1;
	}
}
