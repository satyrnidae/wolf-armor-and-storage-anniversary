// The personality of a tamed adult wolf. It decides which targets the wolf accepts and in which order it ranks them.
// The rules take plain flags, so they do not depend on the game classes. WolfTargeting reads the flags from entities.
// The personality is saved in the mod state of the wolf. The default is normal, which is the vanilla behavior.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import java.util.Locale;

public enum WolfPersonality {
	TIMID,
	CAUTIOUS,
	NORMAL,
	GALLANT,
	AGGRESSIVE;

	/** Why a wolf gets a target. */
	public enum Reason {
		/** A mob hurt the owner. This is the vanilla owner protection goal. */
		OWNER_HURT_BY,
		/** The owner hurt a mob. This is the vanilla owner command goal. */
		COMMAND,
		/** A mob hurt the wolf. */
		HURT_BY,
		/** The wolf found the mob by itself, with a scan or by any other goal. */
		PROXIMITY
	}

	/** Whom a mob targets. The rank of the mob depends on it. */
	public enum Threat {
		OWNER,
		SELF,
		ALLY,
		NONE
	}

	/**
	 * The facts about a possible target that the rules need.
	 *
	 * @param creeper    the target is a Creeper
	 * @param skeleton   the target is a skeleton of any kind
	 * @param hostile    the target is a Monster, or a mob that is angry at the owner or at the wolf
	 * @param passive    the target is a mob that is not hostile and not a player
	 * @param player     the target is a player
	 * @param tinySlime  the target is a slime of size 1. A magma cube is not a tiny slime.
	 * @param calmNeutral the target is a neutral mob that is not angry
	 * @param ignored    the target is in the ignore tag of this personality. A gallant or aggressive wolf does not
	 *                   scan for it.
	 * @param threat     whom the target attacks now
	 */
	public record Target(boolean creeper, boolean skeleton, boolean hostile, boolean passive, boolean player,
						 boolean tinySlime, boolean calmNeutral, boolean ignored, Threat threat) {
	}

	/** The rank of a mob that has the given threat. A lower number comes first. */
	public int rank(Threat threat) {
		return switch (this) {
			case AGGRESSIVE -> switch (threat) {
				case SELF -> 0;
				case OWNER -> 1;
				case ALLY -> 2;
				case NONE -> 3;
			};
			default -> switch (threat) {
				case OWNER -> 0;
				case SELF -> 1;
				case ALLY -> 2;
				case NONE -> 3;
			};
		};
	}

	/**
	 * True if a wolf of this personality may take the target for the reason. No personality accepts a Creeper.
	 *
	 * @param cornered true if the wolf has no way to run away, which lets a timid wolf fight back
	 */
	public boolean allows(Reason reason, Target target, boolean cornered) {
		if (target.creeper()) {
			return false;
		}
		return switch (this) {
			case NORMAL -> true;
			case TIMID -> !target.skeleton() && switch (reason) {
				case COMMAND -> target.passive();
				case HURT_BY -> cornered;
				case OWNER_HURT_BY, PROXIMITY -> false;
			};
			case CAUTIOUS -> !target.skeleton() && switch (reason) {
				case COMMAND -> target.passive();
				case HURT_BY, OWNER_HURT_BY -> true;
				case PROXIMITY -> false;
			};
			case GALLANT -> !target.tinySlime() && (reason != Reason.PROXIMITY
				|| target.hostile() && target.threat() != Threat.NONE && !target.ignored());
			case AGGRESSIVE -> reason != Reason.PROXIMITY
				|| target.hostile() && !target.calmNeutral() && !target.ignored();
		};
	}

	/** True if the personality scans for targets by itself. */
	public boolean scans() {
		return this == GALLANT || this == AGGRESSIVE;
	}

	/** The name in the save data and in the command. */
	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** The name for the player, for example in the title of the wolf menu. */
	public String label() {
		String id = this.id();
		return Character.toUpperCase(id.charAt(0)) + id.substring(1);
	}

	/** The personality at the index, counted from timid. The index must be 0 to 4. */
	public static WolfPersonality random(int index) {
		return values()[index];
	}

	/**
	 * The personality of a pup. It is the average of the two parents, by the order timid to aggressive. If the average
	 * falls between 2 personalities, for example for adjacent parents, the pup gets one of the two. The flag chooses it.
	 */
	public static WolfPersonality blend(WolfPersonality first, WolfPersonality second, boolean higher) {
		int sum = first.ordinal() + second.ordinal();
		return values()[sum / 2 + (sum % 2 != 0 && higher ? 1 : 0)];
	}

	/** The translation key of the label. The lang file of the mod defines it. */
	public String translationKey() {
		return "wolfarmor.personality." + this.id();
	}

	/** The personality with the given id. An unknown or missing id gives normal. */
	public static WolfPersonality byId(String id) {
		if (id != null) {
			for (WolfPersonality personality : values()) {
				if (personality.id().equals(id)) {
					return personality;
				}
			}
		}
		return NORMAL;
	}
}
