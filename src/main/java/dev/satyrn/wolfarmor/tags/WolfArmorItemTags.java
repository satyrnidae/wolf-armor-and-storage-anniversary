// The item tags of the mod, like ItemTags of the game. The datapack of the mod defines them, and a data pack may add
// more items to each one. The providers in data.provider.server write the default contents.
package dev.satyrn.wolfarmor.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class WolfArmorItemTags {
	/** Items that attach a chest. The datapack of the mod defines the tag. */
	public static final TagKey<Item> CHEST = bind("equipment/chest");

	/** Items that fit the body armor slot of the wolf menu. The datapack of the mod defines the tag. */
	public static final TagKey<Item> ARMOR = bind("equipment/armor");

	/** Items that hang from the collar of a wolf. The default items are the totem of undying and the bell. */
	public static final TagKey<Item> CHARMS = bind("equipment/charms");

	/** Items that fit the main hand slot of the wolf menu. The datapack of the mod defines the tag. */
	public static final TagKey<Item> MAIN_HAND = bind("equipment/main_hand");

	/** Items that fit the off hand slot of the wolf menu. The datapack of the mod defines the tag. */
	public static final TagKey<Item> OFF_HAND = bind("equipment/off_hand");

	/** Ammo that the off hand slot accepts and that the quiver counts. The default items are arrows and rockets. */
	public static final TagKey<Item> OFFHAND_PROJECTILES = bind("offhand_projectiles");

	/** Items that the wolf holds by the handle in its mouth, like an axe. The datapack of the mod defines the tag. */
	public static final TagKey<Item> HELD_BY_HANDLE = bind("equipment/held/by_handle");

	/** Items that the wolf holds like a sword, and that lie on its back like a sword. A datapack may add more. */
	public static final TagKey<Item> HELD_AS_SWORD = bind("equipment/held/as_sword");

	/** Items that the wolf holds like a spear, and that lie on its back like a spear. A datapack may add more. */
	public static final TagKey<Item> HELD_AS_SPEAR = bind("equipment/held/as_spear");

	/** Items that the wolf holds like a trident, and that lie on its back like a trident. A datapack may add more. */
	public static final TagKey<Item> HELD_AS_TRIDENT = bind("equipment/held/as_trident");

	/** Items that lie across the back like a bow. A datapack may add more. */
	public static final TagKey<Item> ON_BACK_SLUNG = bind("equipment/on_back/slung");

	/** Items that lie along the back like a spear. They use the long held model. A datapack may add more. */
	public static final TagKey<Item> ON_BACK_POLEARM = bind("equipment/on_back/polearm");

	/** Items that lie on the back like a shield. A datapack may add more. */
	public static final TagKey<Item> ON_BACK_SHIELD = bind("equipment/on_back/shield");

	/** Items that lie across the back like a crossbow, at another angle than a bow. A datapack may add more. */
	public static final TagKey<Item> ON_BACK_ANGLE_OFFSET_SLUNG = bind("equipment/on_back/angle_offset_slung");

	/** Items in the chest that hang from the side of the wolf. The datapack of the mod defines the tag. */
	public static final TagKey<Item> ON_BACK_HUNG_FROM_SIDE = bind("equipment/on_back/hung_from_side");

	private WolfArmorItemTags() {
	}

	private static TagKey<Item> bind(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", path));
	}
}
