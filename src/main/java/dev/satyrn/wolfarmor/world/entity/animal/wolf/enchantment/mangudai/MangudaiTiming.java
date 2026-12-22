// The fire speed of a Mangudai rider, in ticks. The numbers come from the vanilla mobs that use the same weapon. The
// Skeleton draws a bow for 20 ticks. The Pillager loads a crossbow and holds it for 20 to 39 ticks. The Drowned throws
// a trident every 40 ticks. The bow also uses the closeness rule of RangedAttackGoal. A target that is closer gets a
// faster and weaker shot. The class has no game classes, so a test can run it.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

public final class MangudaiTiming {
	/** The bow draw time, as RangedBowAttackGoal. */
	public static final int BOW_DRAW = 20;
	/** The wait after a bow shot at the closest and at the farthest distance. */
	public static final int BOW_WAIT_MIN = 20;
	public static final int BOW_WAIT_MAX = 40;
	public static final double BOW_RANGE = 15.0D;
	/** The crossbow hold after the load is 20 plus a random number below this. */
	public static final int CROSSBOW_HOLD_BASE = 20;
	public static final int CROSSBOW_HOLD_RANDOM = 20;
	public static final double CROSSBOW_RANGE = 8.0D;
	/** The Drowned throws every 40 ticks. The raise of the trident is the end of that wait. */
	public static final int TRIDENT_CYCLE = 40;
	public static final int TRIDENT_RAISE = 10;
	public static final double TRIDENT_RANGE = 10.0D;
	/** The wolf with a spear rider starts a charge at this distance, in blocks. */
	public static final double SPEAR_RANGE = 10.0D;
	/** The lowest power of a bow shot, as RangedAttackGoal. */
	public static final float MIN_POWER = 0.1F;

	private MangudaiTiming() {
	}

	/** The range at which the rider shoots. */
	public static double range(MangudaiKind kind) {
		return switch (kind) {
			case BOW -> BOW_RANGE;
			case CROSSBOW -> CROSSBOW_RANGE;
			case TRIDENT -> TRIDENT_RANGE;
			case SPEAR -> SPEAR_RANGE;
			case NONE -> 0.0D;
		};
	}

	/** The length of the draw phase. For a crossbow it is the load time of the item, with Quick Charge. */
	public static int draw(MangudaiKind kind, int crossbowCharge) {
		return switch (kind) {
			case BOW -> BOW_DRAW;
			case CROSSBOW -> Math.max(1, crossbowCharge);
			case TRIDENT -> TRIDENT_RAISE;
			case SPEAR, NONE -> 0;
		};
	}

	/** The distance as a part of the range, from 0 to 1. */
	public static double closeness(MangudaiKind kind, double distance) {
		double range = range(kind);
		return range <= 0.0D ? 1.0D : Math.max(0.0D, Math.min(1.0D, distance / range));
	}

	/** The wait after a shot. A crossbow has none, because the next load starts at once, as for a Pillager. */
	public static int wait(MangudaiKind kind, double distance) {
		return switch (kind) {
			case BOW -> (int) Math.floor(closeness(kind, distance) * (BOW_WAIT_MAX - BOW_WAIT_MIN) + BOW_WAIT_MIN);
			case TRIDENT -> TRIDENT_CYCLE - TRIDENT_RAISE;
			case CROSSBOW, SPEAR, NONE -> 0;
		};
	}

	/** The hold after the load of a crossbow. The roll is a random number from 0 to CROSSBOW_HOLD_RANDOM - 1. */
	public static int hold(MangudaiKind kind, int roll) {
		return kind == MangudaiKind.CROSSBOW ? CROSSBOW_HOLD_BASE + Math.max(0, Math.min(CROSSBOW_HOLD_RANDOM - 1, roll)) : 0;
	}

	/** The power of a shot. Only a bow changes it. A closer target gets a weaker arrow. */
	public static float power(MangudaiKind kind, double distance) {
		if (kind != MangudaiKind.BOW) {
			return 1.0F;
		}
		return (float) Math.max(MIN_POWER, Math.min(1.0D, distance / BOW_RANGE));
	}

	/**
	 * The part of the draw at which a bow or a crossbow shows the next pull picture. The numbers are from the item models.
	 */
	public static final double PULL_1 = 0.65D;
	public static final double PULL_2 = 0.9D;

	/**
	 * The item definition of the weapon in a pull stage, or null if the weapon shows its plain model. The progress is the
	 * part of the phase that is past, from 0 to 1. A trident has no stages.
	 */
	public static String stage(MangudaiKind kind, MangudaiState.Phase phase, double progress) {
		String name = switch (kind) {
			case BOW -> "mangudai_bow_pull_";
			case CROSSBOW -> "mangudai_crossbow_pull_";
			default -> null;
		};
		if (name == null) {
			return null;
		}
		if (kind == MangudaiKind.CROSSBOW && phase == MangudaiState.Phase.HOLD) {
			return "mangudai_crossbow_arrow";
		}
		if (phase != MangudaiState.Phase.DRAW) {
			return null;
		}
		return name + (progress < PULL_1 ? 0 : progress < PULL_2 ? 1 : 2);
	}
}
