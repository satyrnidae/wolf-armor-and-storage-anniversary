// Decides which enchantments a wolf armor stack accepts. A wolf armor stack rides a horse armor base item, so the
// vanilla item tests refuse it. EnchantmentMixin asks this class for a wolf armor stack. The allow list is the
// enchantment tag wolfarmor:wolf_armor. A mixin on Enchantment has no holder, so the class keeps the enchantments in
// a set. The set is rebuilt when tags load. An empty set refuses all.
package dev.satyrn.wolfarmor.world.item.enchantment;

import dev.satyrn.wolfarmor.advancements.WolfAdvancements;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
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
		Set<Object> identity = Collections.newSetFromMap(new IdentityHashMap<>());
		identity.addAll(enchantments);
		accepted = identity;
	}

	/** Rebuilds the allow list from the tag. Call it when tags load. */
	public static void reload(HolderLookup.Provider registries) {
		reload(registries.lookupOrThrow(Registries.ENCHANTMENT).get(TAG).map(set -> set.stream().map(Holder::value).toList())
			.orElse(List.of()));
	}

	/** The stack of the forEachModifier call that runs on this thread. The attribute lambda has no stack of its own. */
	private static final ThreadLocal<ItemStack> MODIFIER_STACK = new ThreadLocal<>();

	/** Marks the stack that forEachModifier visits. Pass null to clear it. */
	public static void setModifierStack(ItemStack stack) {
		if (stack == null) {
			MODIFIER_STACK.remove();
		} else {
			MODIFIER_STACK.set(stack);
		}
	}

	/** The stack that forEachModifier visits, or null. */
	public static ItemStack modifierStack() {
		return MODIFIER_STACK.get();
	}

	/**
	 * Slot test of an enchantment effect. The vanilla result wins if it is true. The body slot is not in the group
	 * armor, so an enchanted wolf armor has no effect in vanilla. For a wolf armor stack in the body slot, an
	 * enchantment that lists any armor group, or the body group, counts as matching.
	 */
	public static boolean matchingSlot(boolean vanilla, EquipmentSlot slot, boolean wolfArmor,
		Collection<EquipmentSlotGroup> groups) {
		if (vanilla) {
			return true;
		}
		if (slot != EquipmentSlot.BODY || !wolfArmor) {
			return false;
		}
		for (EquipmentSlotGroup group : groups) {
			if (group == EquipmentSlotGroup.ARMOR || group == EquipmentSlotGroup.HEAD || group == EquipmentSlotGroup.CHEST
				|| group == EquipmentSlotGroup.LEGS || group == EquipmentSlotGroup.FEET || group == EquipmentSlotGroup.BODY) {
				return true;
			}
		}
		return false;
	}

	/** Slot test of an enchantment effect for a stack. The stack may be null, then the vanilla result stands. */
	public static boolean matchingSlot(boolean vanilla, Enchantment enchantment, EquipmentSlot slot, ItemStack stack) {
		if (vanilla || stack == null) {
			return vanilla;
		}
		return matchingSlot(false, slot, isWolfArmor(stack), enchantment.definition().slots());
	}

	/** True if a player may take the armor off. A cursed stack stays, except for a creative player, as in vanilla. */
	public static boolean canRemove(boolean cursed, boolean creative) {
		return !cursed || creative;
	}

	/** True if the player may take the stack off a wolf. The stack has Curse of Binding if it prevents armor change. */
	public static boolean canRemove(ItemStack stack, Player player) {
		return canRemove(EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE),
			player.isCreative());
	}

	/** True if a wolf armor stack accepts the enchantment. */
	public static boolean accepts(Object enchantment) {
		return accepted.contains(enchantment);
	}
}
