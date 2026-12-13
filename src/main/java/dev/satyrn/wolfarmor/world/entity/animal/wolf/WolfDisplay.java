// The items that a wolf shows on its body. The code finds them in all slots of the wolf. The slots are the main hand,
// the off hand and the chest. The server finds them and sends them to the clients with the mod, because the chest stays
// on the server. Slung: the first bow, crossbow, sword, spear or trident in the chest. Sides: the first 2 items of
// the tag wolfarmor:equipment/on_back/hung_from_side. Charm: the totem in the off hand, or the first item of
// the tag wolfarmor:equipment/charms.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;

/**
 * The items of a wolf on its body. The chest item that the Mangudai rider holds is not the slung item.
 */
public record WolfDisplay(ItemStack slung, ItemStack side1, ItemStack side2, ItemStack charm) {
	public static final WolfDisplay EMPTY =
		new WolfDisplay(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

	/**
	 * True if an item hangs from the side of the wolf. An item of the tag chest_side_mount_items hangs from the chest.
	 * In a hand, it hangs only if the main hand refuses it, so an axe stays in the mouth and a pickaxe hangs.
	 */
	public static boolean sideMounted(boolean sideMountTag, boolean validMainHand, boolean inChest) {
		return sideMountTag && (inChest || !validMainHand);
	}

	/** Finds the items. During a meal, the real main hand item is in the stash, so it counts from there. */
	public static WolfDisplay of(Wolf wolf) {
		WolfData data = WolfStorage.of(wolf);
		ItemStack main = data.swapped ? data.stash : wolf.getMainHandItem();
		ItemStack off = wolf.getOffhandItem();
		List<ItemStack> chest = new ArrayList<>();
		SimpleContainer carried = data.carried();
		for (int i = 0; i < carried.getContainerSize(); i++) {
			chest.add(carried.getItem(i));
		}
		// The weapon slot comes first for tools and bows. The off hand comes first for charms.
		List<ItemStack> toolOrder = new ArrayList<>(List.of(main, off));
		toolOrder.addAll(chest);
		List<ItemStack> charmOrder = new ArrayList<>(List.of(off, main));
		charmOrder.addAll(chest);

		ItemStack slung = ItemStack.EMPTY;
		List<ItemStack> sides = new ArrayList<>();
		for (int i = 0; i < toolOrder.size(); i++) {
			ItemStack stack = toolOrder.get(i);
			// The wolf wields an axe from a hand in its mouth. It hangs from the side only when it is in the chest.
			boolean sideTool = sideMounted(stack.is(WolfArmorItemTags.ON_BACK_HUNG_FROM_SIDE),
				stack.is(WolfArmorItemTags.MAIN_HAND), i >= 2);
			// Only the chest counts for the back. The first 2 entries are the hands, where the wolf wields a sword or a spear.
			// The rider holds its source item, so it does not lie on the back.
			boolean riderItem = data.mangudai.present() && data.mangudai.slot == i - 2;
			if (slung.isEmpty() && i >= 2 && WolfGear.isSlungWeapon(stack) && !riderItem) {
				slung = stack.copyWithCount(1);
			} else if (sides.size() < 2 && sideTool) {
				sides.add(stack.copyWithCount(1));
			}
		}
		ItemStack charm = charmSource(wolf).copyWithCount(1);
		return new WolfDisplay(slung, sides.isEmpty() ? ItemStack.EMPTY : sides.get(0),
			sides.size() < 2 ? ItemStack.EMPTY : sides.get(1), charm);
	}

	/**
	 * The real stack that the wolf shows as the charm. It is the totem in the off hand, or the first charm tag item in the
	 * off hand, the main hand or the chest. Empty if the wolf has none. A totem here also saves the wolf from death.
	 */
	public static ItemStack charmSource(Wolf wolf) {
		WolfData data = WolfStorage.of(wolf);
		ItemStack main = data.swapped ? data.stash : wolf.getMainHandItem();
		ItemStack off = wolf.getOffhandItem();
		if (!off.isEmpty() && WolfGear.isTotem(off) && off.has(DataComponents.DEATH_PROTECTION)) {
			return off;
		}
		List<ItemStack> order = new ArrayList<>(List.of(off, main));
		SimpleContainer carried = data.carried();
		for (int i = 0; i < carried.getContainerSize(); i++) {
			order.add(carried.getItem(i));
		}
		// A charm with death protection comes first, so a plain charm does not hide a totem that saves the wolf.
		for (ItemStack stack : order) {
			if (WolfGear.isCharm(stack) && stack.has(DataComponents.DEATH_PROTECTION)) {
				return stack;
			}
		}
		for (ItemStack stack : order) {
			if (WolfGear.isCharm(stack)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/**
	 * Uses the totem that the wolf shows as the charm. It acts as a vanilla totem. It takes 1 item, sets the health to 1,
	 * and applies the effects of the item. Returns false if the charm has no death protection.
	 */
	public static boolean useCharmTotem(Wolf wolf) {
		ItemStack stack = charmSource(wolf);
		DeathProtection protection = stack.get(DataComponents.DEATH_PROTECTION);
		if (protection == null) {
			return false;
		}
		ItemStack used = stack.copy();
		stack.shrink(1);
		WolfStorage.of(wolf).mangudai.dirty = true;
		wolf.setHealth(1.0F);
		protection.applyEffects(used, wolf);
		wolf.level().broadcastEntityEvent(wolf, (byte) 35);
		return true;
	}

	/** True if both show the same items. */
	public boolean sameAs(WolfDisplay other) {
		return ItemStack.matches(this.slung, other.slung) && ItemStack.matches(this.side1, other.side1)
			&& ItemStack.matches(this.side2, other.side2) && ItemStack.matches(this.charm, other.charm);
	}
}
