// Tells which gear items a wolf wears on its back. They are a shield, a totem or a bell. The code finds the items by
// component, so a modded item with the same component works. A shield or a totem works in the off hand and in the main
// hand of the wolf.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.CustomData;

public final class WolfGear {
	private WolfGear() {
	}

	public static boolean isShield(ItemStack stack) {
		return stack.has(DataComponents.BLOCKS_ATTACKS);
	}

	/** Items that hang from the collar of a wolf. The default items are the totem of undying and the bell. */
	public static final TagKey<Item> CHARMS =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "charms"));

	/** The custom data that marks an item as a charm: {wolfarmor: {is_charm: 1b}}. */
	private static final CompoundTag CHARM_DATA = new CompoundTag();

	static {
		CompoundTag mod = new CompoundTag();
		mod.putByte("is_charm", (byte) 1);
		CHARM_DATA.put("wolfarmor", mod);
	}

	/** True if the item is in the charm tag or has the custom data {wolfarmor: {is_charm: 1b}}. */
	public static boolean isCharm(ItemStack stack) {
		if (stack.is(CHARMS)) {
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

	/** True for a spear or a trident. These use the held model, which is long, so they lie on the back differently. */
	public static boolean isPolearm(ItemStack stack) {
		return stack.is(ItemTags.SPEARS) || stack.is(Items.TRIDENT);
	}

	/** True for a launcher, a sword, a spear or a trident. The first one in the chest lies on the back of the wolf. */
	public static boolean isSlungWeapon(ItemStack stack) {
		return isLauncher(stack) || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.SPEARS) || stack.is(Items.TRIDENT);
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
			ItemStack rest = data.chest ? data.inventory.addItem(stack) : stack;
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
