// The enchantment rules for wolf armor, as the enchantment mixins see them. The mixins call this interface only.
// WolfArmorServices holds the active instance. The vanilla instance changes nothing.
package dev.satyrn.wolfarmor.services;

import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public interface WolfArmorEnchantRules {
	/** The rules that leave the vanilla result unchanged. */
	WolfArmorEnchantRules VANILLA = new WolfArmorEnchantRules() {
		@Override
		public boolean isWolfArmor(ItemStack stack) {
			return false;
		}

		@Override
		public boolean accepts(Enchantment enchantment) {
			return false;
		}

		@Override
		public boolean matchingSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot, ItemStack stack) {
			return vanilla;
		}

		@Override
		public boolean matchingModifierSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot) {
			return vanilla;
		}

		@Override
		public <T> T withModifierStack(ItemStack stack, Supplier<T> body) {
			return body.get();
		}
	};

	/** True if the stack is wolf armor of this mod. Vanilla horse armor is not. */
	boolean isWolfArmor(ItemStack stack);

	/** True if a wolf armor stack accepts the enchantment. */
	boolean accepts(Enchantment enchantment);

	/** Slot test of an enchantment effect for a stack. The vanilla result wins if it is true. */
	boolean matchingSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot, ItemStack stack);

	/** Slot test of an enchantment effect for the stack that the running withModifierStack call visits. */
	boolean matchingModifierSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot);

	/** Runs the body with the stack marked as the stack of the modifier visit on this thread. */
	<T> T withModifierStack(ItemStack stack, Supplier<T> body);
}
