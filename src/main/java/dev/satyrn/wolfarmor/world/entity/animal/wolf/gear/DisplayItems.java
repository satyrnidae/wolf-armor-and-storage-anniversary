// The items that a wolf shows on its body. The code finds them in all slots of the wolf. The slots are the main hand,
// the off hand and the chest. The server finds them and sends them to the clients with the mod, because the chest stays
// on the server. Slung: the main hand bow, crossbow, or enchanted spear or trident, else the first bow, crossbow,
// sword, spear or trident in the chest. Sides: the first 2 items of
// the tag wolfarmor:equipment/on_back/hung_from_side. Charm: the totem in the off hand, or the first item of
// the tag wolfarmor:equipment/charms in the off hand or the main hand. The chest gives no charm. Quiver: the arrows
// that the ammo count of the off hand and the plain chest shows.
// Ammo: one item of the first ammo stack, which sets the arrow texture of the quiver.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.level.Level;

/**
 * The items of a wolf on its body. The main hand item that the Mangudai rider holds is not the slung item.
 */
public record DisplayItems(ItemStack slung, ItemStack side1, ItemStack side2, ItemStack charm, int quiver,
	ItemStack ammo) {
	/** The quiver state of a wolf that shows no quiver. The other states are the arrows in the quiver, 0 or more. */
	public static final int QUIVER_HIDDEN = -1;

	public static final DisplayItems EMPTY =
		new DisplayItems(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, QUIVER_HIDDEN,
			ItemStack.EMPTY);

	/**
	 * The quiver state from the ammo count. The quiver model sets the number of arrows. One ammo shows the first arrow.
	 * The other arrows turn on at even steps along a stack. The stack size is the max stack size of the arrows in the
	 * quiver. With 6 arrows and a stack of 64, the steps are 1, 11, 22, 33, 43 and 54. The last arrow turns on before
	 * the stack is full, except when the number of arrows is the stack size or more. With no ammo, the quiver is empty
	 * if the main hand holds a bow or a crossbow, and else hidden. A shield on the wolf or a Mangudai rider hides the
	 * quiver, because they clip into it.
	 */
	public static int quiverState(int ammo, int stackSize, boolean launcherInMainHand, boolean shield, boolean rider) {
		if (shield || rider) {
			return QUIVER_HIDDEN;
		}
		if (ammo <= 0) {
			return launcherInMainHand ? 0 : QUIVER_HIDDEN;
		}
		int arrows = QuiverParts.ARROWS.size();
		return (int) Math.min(arrows, ((long) ammo * arrows + stackSize - 1) / stackSize);
	}

	/** The ammo of a stack that the quiver counts, or 0 for another item. */
	private static int ammoOf(ItemStack stack) {
		return stack.is(WolfArmorItemTags.OFFHAND_PROJECTILES) ? stack.getCount() : 0;
	}

	/**
	 * True if an item hangs from the side of the wolf. An item of the tag chest_side_mount_items hangs from the chest.
	 * In a hand, it hangs only if the main hand refuses it, so an axe stays in the mouth and a pickaxe hangs.
	 */
	public static boolean sideMounted(boolean sideMountTag, boolean validMainHand, boolean inChest) {
		return sideMountTag && (inChest || !validMainHand);
	}

	/**
	 * True if a main hand item lies on the back and not in the mouth. A bow or a crossbow always does, because it has no
	 * mouth model. A spear or a trident does if it has the Mangudai enchantment.
	 */
	public static boolean mainHandOnBack(boolean launcher, boolean polearm, boolean enchanted) {
		return launcher || polearm && enchanted;
	}

	/** The rule of {@link #mainHandOnBack(boolean, boolean, boolean)} for a stack. The client uses it too. */
	public static boolean mainHandOnBack(ItemStack main, Level level) {
		if (main.isEmpty() || !Gear.isSlungWeapon(main)) {
			// An item with no back pose stays in the mouth, so it does not vanish.
			return false;
		}
		MangudaiKind kind = MangudaiKind.of(main);
		// The enchantment is read only for a spear or a trident.
		return Gear.isLauncher(main)
			|| (kind == MangudaiKind.SPEAR || kind == MangudaiKind.TRIDENT) && Mangudai.enchanted(level, main);
	}

	/** Finds the items. During a meal, the real main hand item is in the stash, so it counts from there. */
	public static DisplayItems of(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		ItemStack main = data.swapped ? data.stash : wolf.getMainHandItem();
		ItemStack off = wolf.getOffhandItem();
		List<ItemStack> chest = new ArrayList<>();
		var carried = data.carried();
		for (int i = 0; i < carried.getContainerSize(); i++) {
			chest.add(carried.getItem(i));
		}
		// The weapon slot comes first for tools and bows. The off hand comes first for charms.
		List<ItemStack> toolOrder = new ArrayList<>(List.of(main, off));
		toolOrder.addAll(chest);
		List<ItemStack> charmOrder = new ArrayList<>(List.of(off, main));
		charmOrder.addAll(chest);

		// The main hand comes first for the back. The rider holds that item, so then the back shows nothing for it.
		ItemStack slung = !data.mangudai.present() && mainHandOnBack(main, wolf.level())
			? main.copyWithCount(1) : ItemStack.EMPTY;
		List<ItemStack> sides = new ArrayList<>();
		for (int i = 0; i < toolOrder.size(); i++) {
			ItemStack stack = toolOrder.get(i);
			// The wolf wields an axe from a hand in its mouth. It hangs from the side only when it is in the chest.
			boolean sideTool = sideMounted(stack.is(WolfArmorItemTags.ON_BACK_HUNG_FROM_SIDE),
				stack.is(WolfArmorItemTags.MAIN_HAND), i >= 2);
			// Only the chest counts for the back, except the main hand item of the rule above. The other hand entries are
			// where the wolf wields a sword or a spear.
			if (slung.isEmpty() && i >= 2 && Gear.isSlungWeapon(stack)) {
				slung = stack.copyWithCount(1);
			} else if (sides.size() < 2 && sideTool) {
				sides.add(stack.copyWithCount(1));
			}
		}
		ItemStack charm = charmSource(wolf).copyWithCount(1);
		// The ammo of the off hand and the plain chest. A copper or an ender chest gives an empty list.
		int ammo = ammoOf(off);
		for (ItemStack stack : chest) {
			ammo += ammoOf(stack);
		}
		// The first arrow stack sets the kind of arrow in the quiver. The off hand comes first. A rocket counts only if
		// no arrow is there.
		ItemStack kind = ItemStack.EMPTY;
		for (boolean rockets : new boolean[] {false, true}) {
			if (!kind.isEmpty()) {
				break;
			}
			List<ItemStack> order = new ArrayList<>(List.of(off));
			order.addAll(chest);
			for (ItemStack stack : order) {
				if (ammoOf(stack) > 0 && stack.is(Items.FIREWORK_ROCKET) == rockets) {
					kind = stack.copyWithCount(1);
					break;
				}
			}
		}
		return new DisplayItems(slung, sides.isEmpty() ? ItemStack.EMPTY : sides.get(0),
			sides.size() < 2 ? ItemStack.EMPTY : sides.get(1), charm, quiverState(ammo, kind.getMaxStackSize(), Gear.isLauncher(main),
			Gear.shieldSlot(wolf) != null, data.mangudai.present()), kind);
	}

	/**
	 * The real stack that the wolf shows as the charm. It is the totem in the off hand, or the first charm tag item in the
	 * off hand or the main hand. The chest never gives a charm. Empty if the wolf has none. A totem here also saves the
	 * wolf from death.
	 */
	public static ItemStack charmSource(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		return charmFrom(data.swapped ? data.stash : wolf.getMainHandItem(), wolf.getOffhandItem());
	}

	/** The charm among the two hands. The off hand comes first. */
	static ItemStack charmFrom(ItemStack main, ItemStack off) {
		return switch (charmHand(!off.isEmpty() && Gear.isTotem(off) && off.has(DataComponents.DEATH_PROTECTION),
			Gear.isCharm(off), off.has(DataComponents.DEATH_PROTECTION), Gear.isCharm(main),
			main.has(DataComponents.DEATH_PROTECTION))) {
			case OFF -> off;
			case MAIN -> main;
			case NONE -> ItemStack.EMPTY;
		};
	}

	/** The hand that gives the charm. */
	enum CharmHand {
		OFF, MAIN, NONE
	}

	/**
	 * Picks the charm hand from flags. A totem of the off hand wins. Then a charm with death protection wins, so a plain
	 * charm does not hide a totem that saves the wolf. The off hand wins a tie. The chest is not an input.
	 */
	static CharmHand charmHand(boolean offTotem, boolean offCharm, boolean offProtects, boolean mainCharm,
		boolean mainProtects) {
		if (offTotem || offCharm && offProtects) {
			return CharmHand.OFF;
		}
		if (mainCharm && mainProtects) {
			return CharmHand.MAIN;
		}
		return offCharm ? CharmHand.OFF : mainCharm ? CharmHand.MAIN : CharmHand.NONE;
	}

	/**
	 * Uses the totem that the wolf shows as the charm. It acts as a vanilla totem. It takes 1 item, sets the health to 1,
	 * and applies the effects of the item. Returns false if the charm has no death protection.
	 */
	public static boolean useCharmTotem(Wolf wolf, DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && useCharmTotem(wolf);
	}

	/** Same as the overload with a damage source, for damage that the totem always counters. */
	public static boolean useCharmTotem(Wolf wolf) {
		ItemStack stack = charmSource(wolf);
		DeathProtection protection = stack.get(DataComponents.DEATH_PROTECTION);
		if (protection == null) {
			return false;
		}
		ItemStack used = stack.copy();
		stack.shrink(1);
		WolfHooks.of(wolf).mangudai.dirty = true;
		wolf.setHealth(1.0F);
		protection.applyEffects(used, wolf);
		wolf.level().broadcastEntityEvent(wolf, (byte) 35);
		return true;
	}

	/** True if both show the same items. */
	public boolean sameAs(DisplayItems other) {
		return ItemStack.matches(this.slung, other.slung) && ItemStack.matches(this.side1, other.side1)
			&& ItemStack.matches(this.side2, other.side2) && ItemStack.matches(this.charm, other.charm)
			&& this.quiver == other.quiver && ItemStack.matches(this.ammo, other.ammo);
	}
}
