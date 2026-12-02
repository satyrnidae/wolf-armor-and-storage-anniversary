// Builds the name that a client without the mod sees for a wolf. The real custom name is never changed.
// The name ends with the chest sprite and then the weapon sprite, both from the items atlas.
package dev.satyrn.wolfarmor.net;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

public final class WolfName {
	private static final Identifier ITEMS_ATLAS = Identifier.withDefaultNamespace("items");
	private static final Identifier CHEST_SPRITE = Identifier.withDefaultNamespace("item/chest_minecart");

	private static final Identifier GUI_ATLAS = Identifier.withDefaultNamespace("gui");
	private static final Identifier HUNGER_SPRITE = Identifier.withDefaultNamespace("hud/food_full");

	private WolfName() {
	}

	/**
	 * The name for a client without the mod, or empty if the wolf carries nothing and the name stays as it is.
	 *
	 * @param base   the custom name of the wolf, or the name of the wolf type
	 * @param chest  true if the wolf has a chest
	 * @param weapon the item id of the weapon, or null if the wolf holds none
	 * @param hunger the food level in drumsticks, or null if the wolf has no hunger
	 */
	public static Optional<Component> compose(Component base, boolean chest, Identifier weapon, Integer hunger) {
		if (!chest && weapon == null && hunger == null) {
			return Optional.empty();
		}
		MutableComponent name = base.copy();
		if (chest) {
			name.append(" ").append(sprite(CHEST_SPRITE));
		}
		if (weapon != null) {
			name.append(" ").append(sprite(weaponSprite(weapon)));
		}
		if (hunger != null) {
			name.append(" " + hunger + "x").append(Component.object(new AtlasSprite(GUI_ATLAS, HUNGER_SPRITE)));
		}
		return Optional.of(name);
	}

	/** The sprite of an item in the items atlas. The path is item/ and the item path. */
	public static Identifier weaponSprite(Identifier item) {
		return Identifier.fromNamespaceAndPath(item.getNamespace(), "item/" + item.getPath());
	}

	private static Component sprite(Identifier sprite) {
		return Component.object(new AtlasSprite(ITEMS_ATLAS, sprite));
	}
}
