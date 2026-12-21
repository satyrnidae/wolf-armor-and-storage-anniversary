// The enchantment rules of the mod. Each rule calls WolfEnchantments. The class also owns the thread local that hands
// the stack of a forEachModifier call to the attribute lambda, which has no stack of its own.
package dev.satyrn.wolfarmor.world.item.enchantment;

import dev.satyrn.wolfarmor.services.WolfArmorEnchantRules;
import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class ModEnchantRules implements WolfArmorEnchantRules {
	/** The stack of the forEachModifier call that runs on this thread. */
	private final ThreadLocal<ItemStack> modifierStack = new ThreadLocal<>();

	@Override
	public boolean isWolfArmor(ItemStack stack) {
		return WolfEnchantments.isWolfArmor(stack);
	}

	@Override
	public boolean accepts(Enchantment enchantment) {
		return WolfEnchantments.accepts(enchantment);
	}

	@Override
	public boolean matchingSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot, ItemStack stack) {
		return WolfEnchantments.matchingSlot(vanilla, enchantment, slot, stack);
	}

	@Override
	public boolean matchingModifierSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot) {
		return WolfEnchantments.matchingSlot(vanilla, enchantment, slot, this.modifierStack.get());
	}

	@Override
	public <T> T withModifierStack(ItemStack stack, Supplier<T> body) {
		ItemStack previous = this.modifierStack.get();
		this.modifierStack.set(stack);
		try {
			return body.get();
		} finally {
			if (previous == null) {
				this.modifierStack.remove();
			} else {
				this.modifierStack.set(previous);
			}
		}
	}
}
