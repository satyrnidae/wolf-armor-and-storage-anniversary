// Tells which gear items a wolf wears on its back. They are a shield, a totem or a bell. The code finds the items by
// component, so a modded item with the same component works. A shield or a totem works in the off hand and in the main
// hand of the wolf.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.CustomData;

public final class WolfGear {
	private WolfGear() {
	}

	/** True for an item of the tag shield_back_items or an item with the blocking component. */
	public static boolean isShield(ItemStack stack) {
		return stack.is(WolfArmorItemTags.ON_BACK_SHIELD) || stack.has(DataComponents.BLOCKS_ATTACKS);
	}

	/** The custom data that marks an item as a charm: {wolfarmor: {is_charm: 1b}}. */
	private static final CompoundTag CHARM_DATA = new CompoundTag();

	static {
		CompoundTag mod = new CompoundTag();
		mod.putByte("is_charm", (byte) 1);
		CHARM_DATA.put("wolfarmor", mod);
	}

	/** True if the item is in the charm tag or has the custom data {wolfarmor: {is_charm: 1b}}. */
	public static boolean isCharm(ItemStack stack) {
		if (stack.is(WolfArmorItemTags.CHARMS)) {
			return true;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.matchedBy(CHARM_DATA);
	}

	/** A totem is an item with death protection that is not a shield. A charm is also a collar charm. */
	public static boolean isTotem(ItemStack stack) {
		return isCharm(stack) || (stack.has(DataComponents.DEATH_PROTECTION) && !isShield(stack));
	}

	/** True for a shield or a totem. The off hand slot accepts these. */
	public static boolean isBackItem(ItemStack stack) {
		return isShield(stack) || isTotem(stack);
	}

	/** True for a bow, a crossbow or a modded item of the same class. A wolf keeps these in the chest only. */
	public static boolean isLauncher(ItemStack stack) {
		return stack.getItem() instanceof ProjectileWeaponItem;
	}

	/** How a wolf holds an item in its mouth. The tags in equipment/held decide. */
	public enum Held {
		NONE,
		SWORD,
		SPEAR,
		TRIDENT
	}

	/** How an item lies on the back of the wolf, besides the shield. The back tags decide. */
	public enum Back {
		NONE,
		/** The pose of a bow. A sword uses it too. */
		SLUNG,
		/** The pose of a spear or a trident. The item uses the long held model. */
		POLEARM,
		/** The pose of a crossbow, at another angle than the bow. */
		ANGLE_OFFSET
	}

	/** The back pose of an item, from the tags in equipment/on_back. */
	public static Back back(ItemStack stack) {
		return back(stack.is(WolfArmorItemTags.ON_BACK_SLUNG), stack.is(WolfArmorItemTags.ON_BACK_POLEARM),
			stack.is(WolfArmorItemTags.ON_BACK_ANGLE_OFFSET_SLUNG), isLauncher(stack));
	}

	/** The pose from the tag flags. A launcher that no tag lists lies like a bow. A pack tag wins over the fallback. */
	public static Back back(boolean slung, boolean polearm, boolean angleOffset, boolean launcher) {
		return angleOffset ? Back.ANGLE_OFFSET : polearm ? Back.POLEARM : slung || launcher ? Back.SLUNG : Back.NONE;
	}

	/** The kind of an item, from the tags sword_held_items, spear_held_items and trident_held_items. */
	public static Held held(ItemStack stack) {
		return held(stack.is(WolfArmorItemTags.HELD_AS_SWORD), stack.is(WolfArmorItemTags.HELD_AS_SPEAR),
			stack.is(WolfArmorItemTags.HELD_AS_TRIDENT));
	}

	/** The kind from the three tag flags. An item in several tags takes the longest reach: trident, spear, sword. */
	public static Held held(boolean sword, boolean spear, boolean trident) {
		return trident ? Held.TRIDENT : spear ? Held.SPEAR : sword ? Held.SWORD : Held.NONE;
	}

	/** True for a spear or a trident. These use the held model, which is long, so they lie on the back differently. */
	public static boolean isPolearm(ItemStack stack) {
		return back(stack) == Back.POLEARM;
	}

	/** True for a launcher, a sword, a spear or a trident. The first one in the chest lies on the back of the wolf. */
	public static boolean isSlungWeapon(ItemStack stack) {
		return back(stack) != Back.NONE;
	}

	/**
	 * Moves a bow or a crossbow out of the hands of the wolf into the chest. If the chest has no room, or the wolf has
	 * no chest, the stack goes to the overflow and the wolf drops it. This repairs a wolf that got one by a command or
	 * by an older version. Returns true if a hand changed.
	 */
	public static boolean evictLaunchers(Wolf wolf, WolfData data) {
		boolean changed = false;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
			ItemStack stack = wolf.getItemBySlot(slot);
			// During a meal the real main hand item waits in the stash.
			if (data.swapped && slot == EquipmentSlot.MAINHAND) {
				continue;
			}
			if (!isLauncher(stack)) {
				continue;
			}
			wolf.setItemSlot(slot, ItemStack.EMPTY);
			// The container of an ender chest wolf is never shown, so the stack goes to the overflow.
			boolean stores = data.chest && WolfChestKind.of(data) != WolfChestKind.ENDER;
			ItemStack rest = stores ? data.inventory.addItem(stack) : stack;
			if (!rest.isEmpty()) {
				data.overflow.add(rest);
			}
			changed = true;
		}
		return changed;
	}

	/** The slot of the shield of the wolf. The off hand comes first. Null if the wolf has none. */
	public static EquipmentSlot shieldSlot(Wolf wolf) {
		if (isShield(wolf.getItemBySlot(EquipmentSlot.OFFHAND))) {
			return EquipmentSlot.OFFHAND;
		}
		return isShield(wolf.getItemBySlot(EquipmentSlot.MAINHAND)) ? EquipmentSlot.MAINHAND : null;
	}
}
