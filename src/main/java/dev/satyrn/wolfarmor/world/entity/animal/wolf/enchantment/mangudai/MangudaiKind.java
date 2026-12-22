// The kind of weapon that a Mangudai rider holds. The kind decides the pose, the ammo and the fire speed.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum MangudaiKind {
	NONE, BOW, CROSSBOW, TRIDENT, SPEAR;

	/** The kind of an item. NONE if the item is not a bow, a crossbow or a trident. */
	public static MangudaiKind of(ItemStack stack) {
		if (stack.getItem() instanceof BowItem) {
			return BOW;
		}
		if (stack.getItem() instanceof CrossbowItem) {
			return CROSSBOW;
		}
		if (stack.is(Items.TRIDENT)) {
			return TRIDENT;
		}
		return stack.is(ItemTags.SPEARS) ? SPEAR : NONE;
	}

	/** The kind for a number from the network. A wrong number gives NONE. */
	public static MangudaiKind byId(int id) {
		MangudaiKind[] all = values();
		return id >= 0 && id < all.length ? all[id] : NONE;
	}
}
