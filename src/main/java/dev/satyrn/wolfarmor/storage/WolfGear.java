// Tells which gear items a wolf wears on its back: a shield or a totem. The items are found by component, so a modded item
// with the same component works. A shield or a totem works in the off hand and in the main hand of the wolf.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public final class WolfGear {
	private WolfGear() {
	}

	public static boolean isShield(ItemStack stack) {
		return stack.has(DataComponents.BLOCKS_ATTACKS);
	}

	/** A totem is an item with death protection that is not a shield. */
	public static boolean isTotem(ItemStack stack) {
		return stack.has(DataComponents.DEATH_PROTECTION) && !isShield(stack);
	}

	/** True for a shield or a totem. The off hand slot accepts these. */
	public static boolean isBackItem(ItemStack stack) {
		return isShield(stack) || isTotem(stack);
	}

	/** The slot of the shield of the wolf. The off hand comes first. Null if the wolf has none. */
	public static EquipmentSlot shieldSlot(Wolf wolf) {
		if (isShield(wolf.getItemBySlot(EquipmentSlot.OFFHAND))) {
			return EquipmentSlot.OFFHAND;
		}
		return isShield(wolf.getItemBySlot(EquipmentSlot.MAINHAND)) ? EquipmentSlot.MAINHAND : null;
	}

	/** The slot of the totem of the wolf. The off hand comes first. Null if the wolf has none. */
	public static EquipmentSlot totemSlot(Wolf wolf) {
		if (isTotem(wolf.getItemBySlot(EquipmentSlot.OFFHAND))) {
			return EquipmentSlot.OFFHAND;
		}
		return isTotem(wolf.getItemBySlot(EquipmentSlot.MAINHAND)) ? EquipmentSlot.MAINHAND : null;
	}
}
