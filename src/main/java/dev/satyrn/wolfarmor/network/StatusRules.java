// The rules of the wolf status for the hearts, armor and food icons. A heart is 4 health points, so a wolf with 40
// health has 10 hearts. The class has no game state. The client uses it for the stats under the name tag, and the
// server uses it for the name of a client without the mod.
package dev.satyrn.wolfarmor.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class StatusRules {
	/** The health points of one heart. */
	public static final int POINTS_PER_HEART = 4;
	/** The icons in one bar of armor or food. */
	public static final int ICONS = 10;

	/** The flags of the effects that change the status icons. */
	public static final int POISON = 1;
	public static final int WITHER = 2;
	public static final int REGENERATION = 4;
	public static final int HUNGER = 8;

	private static final String MOD = "wolfarmor";

	/** The look of the heart sprites. */
	public enum Kind {
		NORMAL(""), POISONED("poisoned_"), WITHERED("withered_");

		private final String prefix;

		Kind(String prefix) {
			this.prefix = prefix;
		}

		/** The start of the sprite name. */
		public String prefix() {
			return this.prefix;
		}
	}

	private StatusRules() {
	}

	/** The kind of the hearts for the effect flags. Poison ranks above wither. */
	public static Kind kind(int effects) {
		return (effects & POISON) != 0 ? Kind.POISONED : (effects & WITHER) != 0 ? Kind.WITHERED : Kind.NORMAL;
	}

	/** The number of health hearts. */
	public static int healthHearts(float maxHealth) {
		return Mth.ceil(maxHealth / POINTS_PER_HEART);
	}

	/** The number of hearts for the absorption, in health points. */
	public static int absorptionHearts(int absorption) {
		return Mth.ceil(absorption / (float) POINTS_PER_HEART);
	}

	/** The number of hearts in all, health and absorption. */
	public static int totalHearts(float maxHealth, int absorption) {
		return healthHearts(maxHealth) + absorptionHearts(absorption);
	}

	/** The filled quarters, 0 to 4, of the heart at the index when the value is in health points. */
	public static int quarters(int points, int heartIndex) {
		return Mth.clamp(points - heartIndex * POINTS_PER_HEART, 0, POINTS_PER_HEART);
	}

	/**
	 * The sprite of a heart with 1 to 4 filled quarters, or the empty container for 0. The full and half hearts are
	 * in the game. The quarter and three quarter hearts are in the resource pack of the mod.
	 */
	public static Identifier heart(String prefix, int quarters) {
		return switch (quarters) {
			case 0 -> Identifier.withDefaultNamespace("hud/heart/container");
			case 1 -> Identifier.fromNamespaceAndPath(MOD, "hud/heart/" + prefix + "one_quarter");
			case 2 -> Identifier.withDefaultNamespace("hud/heart/" + prefix + "half");
			case 3 -> Identifier.fromNamespaceAndPath(MOD, "hud/heart/" + prefix + "three_quarters");
			default -> Identifier.withDefaultNamespace("hud/heart/" + prefix + "full");
		};
	}

	/** The prefix of an absorption heart. A withered wolf shows withered absorption hearts. */
	public static String absorptionPrefix(Kind kind) {
		return kind == Kind.WITHERED ? Kind.WITHERED.prefix() : "absorbing_";
	}

	/** The 10 armor sprites for an armor value. Each icon is 2 armor points. */
	public static List<Identifier> armorIcons(int armor) {
		List<Identifier> icons = new ArrayList<>(ICONS);
		for (int i = 0; i < ICONS; i++) {
			String name = i * 2 + 1 < armor ? "armor_full" : i * 2 + 1 == armor ? "armor_half" : "armor_empty";
			icons.add(Identifier.withDefaultNamespace("hud/" + name));
		}
		return icons;
	}
}
