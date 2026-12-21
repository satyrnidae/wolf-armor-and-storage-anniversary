// Writes the enchantment tags of the mod, and the entries of the mod in two tags of the game. The wolf armor tag lists
// the enchantments that a wolf armor stack accepts. ArmorEnchantments reads it. A data pack may add more.
package dev.satyrn.wolfarmor.data.provider.server;

import static dev.satyrn.wolfarmor.data.provider.Keys.key;

import dev.satyrn.wolfarmor.tags.WolfArmorEnchantmentTags;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class WolfEnchantmentTagsProvider extends FabricTagsProvider<Enchantment> {
	/**
	 * The enchantments that wolf armor accepts. Aqua Affinity and Swift Sneak are out, because a wolf has no attribute for
	 * them. Weapon and tool enchantments are out of scope.
	 */
	public static final List<String> WOLF_ARMOR = List.of("protection", "fire_protection", "blast_protection",
		"projectile_protection", "feather_falling", "thorns", "respiration", "depth_strider", "frost_walker", "soul_speed",
		"unbreaking", "mending", "vanishing_curse", "binding_curse");

	/** The enchantments that exclude each other with Mangudai. */
	private static final TagKey<Enchantment> MANGUDAI_EXCLUSIVE_SET = TagKey.create(Registries.ENCHANTMENT,
		Identifier.fromNamespaceAndPath("wolfarmor", "exclusive_set/mangudai"));

	public WolfEnchantmentTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Registries.ENCHANTMENT, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		WOLF_ARMOR.forEach(id -> this.tag(WolfArmorEnchantmentTags.WOLF_ARMOR).add(enchantment("minecraft:" + id)));
		this.tag(MANGUDAI_EXCLUSIVE_SET).addAll(enchantments("minecraft:loyalty", "minecraft:riptide"));
		// Mangudai is a treasure enchantment that villagers may trade. WolfEnchantmentProvider writes the enchantment as a
		// JSON file, so the registry lookup of this run does not hold it. The entries are optional for that reason.
		this.tag(EnchantmentTags.TREASURE).addOptional(enchantment("wolfarmor:mangudai"));
		this.tag(EnchantmentTags.TRADEABLE).addOptional(enchantment("wolfarmor:mangudai"));
	}

	private static List<ResourceKey<Enchantment>> enchantments(String... ids) {
		return Arrays.stream(ids).map(WolfEnchantmentTagsProvider::enchantment).toList();
	}

	private static ResourceKey<Enchantment> enchantment(String id) {
		return key(Registries.ENCHANTMENT, id);
	}
}
