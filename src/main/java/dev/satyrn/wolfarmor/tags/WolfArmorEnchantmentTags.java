// The enchantment tags of the mod, like EnchantmentTags of the game.
package dev.satyrn.wolfarmor.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class WolfArmorEnchantmentTags {
	/** The enchantments that a wolf armor stack accepts. A data pack may add more. */
	public static final TagKey<Enchantment> WOLF_ARMOR =
		TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("wolfarmor", "wolf_armor"));

	private WolfArmorEnchantmentTags() {
	}
}
