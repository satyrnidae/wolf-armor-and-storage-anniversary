// Writes the item tags of the mod. A data pack may add more items to each one.
package dev.satyrn.wolfarmor.data.provider.server;

import static dev.satyrn.wolfarmor.data.provider.Keys.key;

import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class WolfItemTagsProvider extends FabricTagsProvider.ItemTagsProvider {
	/** The items that the Mangudai enchantment accepts. */
	private static final TagKey<Item> MANGUDAI_ENCHANTABLE = TagKey.create(Registries.ITEM,
		Identifier.fromNamespaceAndPath("wolfarmor", "enchantable/mangudai"));

	public WolfItemTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		this.tag(WolfArmorItemTags.ARMOR).addAll(items("wolf_armor", "leather_horse_armor",
			"copper_horse_armor", "iron_horse_armor", "golden_horse_armor", "diamond_horse_armor", "netherite_horse_armor"));
		this.tag(WolfArmorItemTags.CHEST).addAll(items("chest", "trapped_chest", "ender_chest",
			"copper_chest", "exposed_copper_chest", "weathered_copper_chest", "oxidized_copper_chest",
			"waxed_copper_chest", "waxed_exposed_copper_chest", "waxed_weathered_copper_chest",
			"waxed_oxidized_copper_chest"));
		// The items that the main hand slot of a wolf accepts.
		this.tag(WolfArmorItemTags.MAIN_HAND).forceAddTag(ItemTags.AXES).forceAddTag(ItemTags.SWORDS)
			.forceAddTag(ItemTags.SPEARS).addAll(items("trident", "mace")).forceAddTag(ItemTags.WOLF_FOOD);
		// The items that the off hand slot of a wolf accepts.
		this.tag(WolfArmorItemTags.OFF_HAND).forceAddTag(WolfArmorItemTags.CHARMS).add(item("shield"));
		// The ammo that the off hand slot accepts and that the quiver counts.
		this.tag(WolfArmorItemTags.OFFHAND_PROJECTILES)
			.addAll(items("arrow", "spectral_arrow", "tipped_arrow", "firework_rocket"));
		// Items that hang from the collar of a wolf.
		this.tag(WolfArmorItemTags.CHARMS).addAll(items("totem_of_undying", "bell"));

		// How the wolf holds an item.
		this.tag(WolfArmorItemTags.HELD_AS_SWORD).forceAddTag(ItemTags.SWORDS);
		this.tag(WolfArmorItemTags.HELD_AS_SPEAR).forceAddTag(ItemTags.SPEARS);
		this.tag(WolfArmorItemTags.HELD_AS_TRIDENT).add(item("trident"));
		// The items that the wolf holds by the handle in its mouth, like an axe.
		this.tag(WolfArmorItemTags.HELD_BY_HANDLE).forceAddTag(ItemTags.AXES).forceAddTag(ItemTags.PICKAXES)
			.forceAddTag(ItemTags.SHOVELS).forceAddTag(ItemTags.HOES).add(item("mace"));

		// How an item lies on the back of the wolf. A bow or crossbow from a mod that no tag lists lies like a bow.
		this.tag(WolfArmorItemTags.ON_BACK_SLUNG).add(item("bow")).forceAddTag(ItemTags.SWORDS).add(item("mace"));
		this.tag(WolfArmorItemTags.ON_BACK_POLEARM).forceAddTag(ItemTags.SPEARS).add(item("trident"));
		this.tag(WolfArmorItemTags.ON_BACK_SHIELD).add(item("shield"));
		this.tag(WolfArmorItemTags.ON_BACK_ANGLE_OFFSET_SLUNG).add(item("crossbow"));
		// The items in the chest that hang from the side of the wolf.
		this.tag(WolfArmorItemTags.ON_BACK_HUNG_FROM_SIDE).forceAddTag(ItemTags.AXES).forceAddTag(ItemTags.PICKAXES)
			.forceAddTag(ItemTags.SHOVELS).forceAddTag(ItemTags.HOES);

		this.tag(MANGUDAI_ENCHANTABLE).addAll(items("bow", "crossbow", "trident")).forceAddTag(ItemTags.SPEARS);
	}

	private static List<ResourceKey<Item>> items(String... ids) {
		return Arrays.stream(ids).map(WolfItemTagsProvider::item).toList();
	}

	private static ResourceKey<Item> item(String id) {
		return key(Registries.ITEM, "minecraft:" + id);
	}
}
