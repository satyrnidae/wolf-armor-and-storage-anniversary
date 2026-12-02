// Builds the name that a client without the mod sees for a wolf. The real custom name is never changed.
// The name ends with the chest sprite and then the weapon and off hand sprites, both from the items atlas.
package dev.satyrn.wolfarmor.net;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

public final class WolfName {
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
	private static final Identifier HUNGER_HALF_SPRITE = Identifier.withDefaultNamespace("hud/food_half");
	private static final Identifier HUNGER_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/food_empty");

	private WolfName() {
	}

	/**
	 * The name for a client without the mod, or empty if the wolf carries nothing and the name stays as it is.
	 *
	 * @param base   the custom name of the wolf, or the name of the wolf type
	 * @param chest  true if the wolf has a chest
	 * @param weapon the item id of the weapon, or null if the wolf holds none
	 * @param offhand the item id of the off hand item, SHIELD for a blocking item, or null if the wolf has none
	 * @param hunger the food level in drumsticks, or null if the wolf has no hunger
	 */
	public static Optional<Component> compose(Component base, boolean chest, Identifier weapon, Identifier offhand,
		Integer hunger) {
		if (!chest && weapon == null && offhand == null && hunger == null) {
			return Optional.empty();
		}
		MutableComponent name = base.copy();
		if (chest) {
			name.append(" ").append(sprite(CHEST_SPRITE));
		}
		if (weapon != null) {
			name.append(" ").append(itemSprite(weapon));
		}
		if (offhand != null) {
			name.append(" ").append(itemSprite(offhand));
		}
		if (hunger != null) {
			name.append(" ").append(hungerLine(hunger));
		}
		return Optional.of(name);
	}

	/** The food level as text: the number and a drumstick sprite. */
	public static Component hungerLine(int drumsticks) {
		return Component.literal(drumsticks + "x").append(Component.object(new AtlasSprite(GUI_ATLAS, HUNGER_SPRITE)));
	}

	/**
	 * The food level as a food bar of 10 drumsticks, as the food bar of the HUD. The level is 0 to 20. Each drumstick is
	 * full, half or empty, so the bar has 20 steps.
	 */
	public static Component foodBar(int level) {
		MutableComponent bar = Component.empty();
		for (int i = 0; i < 10; i++) {
			Identifier sprite = level >= 2 * i + 2 ? HUNGER_SPRITE : level == 2 * i + 1 ? HUNGER_HALF_SPRITE : HUNGER_EMPTY_SPRITE;
			bar.append(Component.object(new AtlasSprite(GUI_ATLAS, sprite)));
		}
		return bar;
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
