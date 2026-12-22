// Builds the name that a client without the mod sees for a wolf. The real custom name is never changed.
// The name ends with the chest sprite and then the weapon and off hand sprites, both from the items atlas.
package dev.satyrn.wolfarmor.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

public final class NameBuilder {
	private static final Identifier ITEMS_ATLAS = Identifier.withDefaultNamespace("items");
	private static final Identifier CHEST_SPRITE = Identifier.withDefaultNamespace("item/chest_minecart");

	/**
	 * Stands for any item with the blocks_attacks component in the off hand. The shield has no sprite in the items atlas,
	 * so the name shows the resistance effect sprite from the gui atlas.
	 */
	public static final Identifier SHIELD = Identifier.fromNamespaceAndPath("wolfarmor", "shield");
	private static final Identifier RESISTANCE_SPRITE = Identifier.withDefaultNamespace("mob_effect/resistance");

	private static final Identifier GUI_ATLAS = Identifier.withDefaultNamespace("gui");
	private static final Identifier HUNGER_SPRITE = Identifier.withDefaultNamespace("hud/food_full");
	private static final Identifier ARMOR_SPRITE = Identifier.withDefaultNamespace("hud/armor_full");

	private NameBuilder() {
	}

	/**
	 * The name for a client without the mod, or empty if the wolf shows nothing and the name stays as it is.
	 *
	 * @param base    the custom name of the wolf, or null if it has none. A wolf without a name shows no name.
	 * @param chest   true if the wolf has a chest
	 * @param weapon  the item id of the weapon, or null if the wolf holds none
	 * @param offhand the item id of the off hand item, SHIELD for a blocking item, or null if the wolf has none
	 * @param status  the status part of the name, see status(), or null
	 */
	public static Optional<Component> compose(Component base, boolean chest, Identifier weapon, Identifier offhand,
		Component status) {
		if (!chest && weapon == null && offhand == null && status == null) {
			return Optional.empty();
		}
		MutableComponent name = Component.empty();
		boolean first = true;
		if (base != null) {
			name.append(base);
			first = false;
		}
		List<Component> parts = new ArrayList<>();
		if (chest) {
			parts.add(sprite(CHEST_SPRITE));
		}
		if (weapon != null) {
			parts.add(itemSprite(weapon));
		}
		if (offhand != null) {
			parts.add(itemSprite(offhand));
		}
		if (status != null) {
			parts.add(status);
		}
		for (Component part : parts) {
			if (!first) {
				name.append(" ");
			}
			name.append(part);
			first = false;
		}
		return Optional.of(name);
	}

	/**
	 * The status part of the name. It has a sprite, "x" and the value for each stat, with a space between the stats. The
	 * stats are the armor, the hearts and the food. A null value leaves out its stat. Returns null if all values are null.
	 *
	 * @param armor the armor value
	 * @param hearts the health in hearts
	 * @param hunger the food level in drumsticks
	 * @param kind the look of the heart sprite
	 */
	public static Component status(Integer armor, Integer hearts, Integer hunger, StatusRules.Kind kind) {
		List<Component> stats = new ArrayList<>();
		if (armor != null) {
			stats.add(stat(ARMOR_SPRITE, armor));
		}
		if (hearts != null) {
			stats.add(stat(StatusRules.heart(kind.prefix(), StatusRules.POINTS_PER_HEART), hearts));
		}
		if (hunger != null) {
			stats.add(stat(HUNGER_SPRITE, hunger));
		}
		if (stats.isEmpty()) {
			return null;
		}
		MutableComponent text = Component.empty();
		for (int i = 0; i < stats.size(); i++) {
			text.append(i == 0 ? Component.empty() : Component.literal(" ")).append(stats.get(i));
		}
		return text;
	}

	private static Component stat(Identifier sprite, int value) {
		return Component.object(new AtlasSprite(GUI_ATLAS, sprite)).append(Component.literal("x" + value));
	}

	/** The sprite component of a held item. SHIELD has no items atlas sprite, so it uses the resistance sprite. */
	private static Component itemSprite(Identifier item) {
		return SHIELD.equals(item) ? Component.object(new AtlasSprite(GUI_ATLAS, RESISTANCE_SPRITE))
			: sprite(weaponSprite(item));
	}

	/** The sprite of an item in the items atlas. The path is item/ and the item path. */
	public static Identifier weaponSprite(Identifier item) {
		return Identifier.fromNamespaceAndPath(item.getNamespace(), "item/" + item.getPath());
	}

	private static Component sprite(Identifier sprite) {
		return Component.object(new AtlasSprite(ITEMS_ATLAS, sprite));
	}
}
