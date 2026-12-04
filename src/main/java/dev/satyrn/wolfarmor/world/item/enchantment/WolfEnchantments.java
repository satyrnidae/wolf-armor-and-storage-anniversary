// Decides which enchantments a wolf armor stack accepts. A wolf armor stack rides a horse armor base item, so the
// vanilla item tests refuse it. EnchantmentMixin asks this class for a wolf armor stack. The allow list is the
// enchantment tag wolfarmor:wolf_armor. A mixin on Enchantment has no holder, so the class keeps the enchantments in
// a set. The set is rebuilt when tags load. An empty set refuses all.
package dev.satyrn.wolfarmor.world.item.enchantment;

import dev.satyrn.wolfarmor.advancements.WolfAdvancements;
import java.util.Collection;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

public final class WolfEnchantments {
	public static final TagKey<Enchantment> TAG =
		TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("wolfarmor", "wolf_armor"));

	private static volatile Set<Object> accepted = Set.of();

	private WolfEnchantments() {
	}

	/** True if the stack is wolf armor of this mod. Vanilla horse armor is not. */
	public static boolean isWolfArmor(ItemStack stack) {
		return WolfAdvancements.isModArmor(stack);
	}

	/** Replaces the allow list. */
	public static void reload(Collection<?> enchantments) {
		accepted = Set.copyOf(enchantments);
	}

	/** Rebuilds the allow list from the tag. Call it when tags load. */
	public static void reload(HolderLookup.Provider registries) {
		reload(registries.lookupOrThrow(Registries.ENCHANTMENT).get(TAG).map(set -> set.stream().map(Holder::value).toList())
			.orElse(java.util.List.of()));
	}

	/** True if a wolf armor stack accepts the enchantment. */
	public static boolean accepts(Object enchantment) {
		return accepted.contains(enchantment);
	}
}
