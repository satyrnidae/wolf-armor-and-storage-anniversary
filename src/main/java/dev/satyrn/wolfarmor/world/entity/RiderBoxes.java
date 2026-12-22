// The boxes of the Mangudai riders. Each weapon has its own rider. A bow has a baby skeleton, a crossbow has a baby
// pillager and a trident has a baby drowned. The numbers come from mangudai_enchant_model.jem, from
// mangudai_enchant_pillager_model.jem and from the baby zombie model of the game. The boxes are in model pixels in the
// frame of an entity model. In that frame, y is down and the front is -z. The origin is the middle of the hips, on the
// top of the back of the wolf. The client model and the datagen of the item model for clients without the mod both read
// this class, so they cannot differ.
package dev.satyrn.wolfarmor.world.entity;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import java.util.ArrayList;
import java.util.List;

public final class RiderBoxes {
	/** The size of the textures of all riders in pixels. */
	public static final int TEXTURE_SIZE = 64;

	/** The height of the eyes above the hips of the skeleton, in pixels. */
	public static final float EYE_HEIGHT = 8.0F;

	/**
	 * A box. The corner is relative to the pivot of its part. The grow is the inflation of the box on every side. The
	 * backface is for the item model of a client without the mod, which draws the outer side of a face only. "all" adds
	 * the inner side to every face. "north" or "south" is for a box with no depth. That face has the picture and the other
	 * face gets a copy of it.
	 */
	public record Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow,
		boolean turned, String backface) {
		public static final String BACK_ALL = "all";

		public Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow,
			boolean turned) {
			this(texU, texV, x, y, z, width, height, depth, grow, turned, "");
		}

		public Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow) {
			this(texU, texV, x, y, z, width, height, depth, grow, false, "");
		}

		public Box(int texU, int texV, float x, float y, float z, int width, int height, int depth) {
			this(texU, texV, x, y, z, width, height, depth, 0.0F, false, "");
		}

		public Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, String backface) {
			this(texU, texV, x, y, z, width, height, depth, 0.0F, false, backface);
		}
	}

	/** A part of the model with its pivot and its boxes. */
	public record Part(String name, float pivotX, float pivotY, float pivotZ, List<Box> boxes) {
	}

	/**
	 * The legs of a rider. A leg is a box of width x length x width that hangs from the hips. The client model turns it
	 * forward. The texture offsets are those of the left and the right leg.
	 */
	public record Leg(int leftU, int rightU, int texV, int width, int length) {
	}

	/** The names of the parts that turn with the head. They have the pivot of the head. */
	public static final List<String> HEAD_PARTS = List.of("hat", "headwear", "nose");

	private static final Leg SKELETON_LEG = new Leg(2, 10, 17, 1, 4);
	private static final Leg PILLAGER_LEG = new Leg(0, 8, 23, 2, 3);
	private static final Leg GOBLIN_LEG = PILLAGER_LEG;
	private static final Leg DROWNED_LEG = new Leg(0, 8, 16, 2, 4);

	private static final List<Part> SKELETON = List.of(
		new Part("body", 0.0F, 0.0F, 0.0F, List.of(new Box(16, 16, -2.0F, -5.0F, -1.0F, 4, 5, 2, Box.BACK_ALL))),
		// The head sits on the neck, at the top of the body. The eyes are about 3 pixels above the neck.
		new Part("head", 0.0F, -5.0F, 0.0F, List.of(new Box(3, 3, -3.0F, -6.0F, -3.0F, 6, 6, 6, Box.BACK_ALL))),
		new Part("hat", 0.0F, -5.0F, 0.0F, List.of(new Box(35, 3, -3.0F, -6.0F, -3.0F, 6, 6, 6, 0.25F))),
		new Part("left_arm", 2.5F, -4.5F, 0.0F, List.of(new Box(30, 17, -0.5F, -0.5F, -0.5F, 1, 5, 1))),
		new Part("right_arm", -2.5F, -4.5F, 0.0F, List.of(new Box(38, 17, -0.5F, -0.5F, -0.5F, 1, 5, 1))),
		leg(SKELETON_LEG, true), leg(SKELETON_LEG, false));

	private static final List<Part> PILLAGER = List.of(
		new Part("body", 0.0F, 0.0F, 0.0F, List.of(new Box(0, 15, -2.0F, -5.0F, -1.5F, 4, 5, 3))),
		new Part("bodywear", 0.0F, 0.0F, 0.0F, List.of(new Box(16, 22, -2.0F, -5.0F, -1.5F, 4, 6, 3, 0.2F))),
		new Part("head", 0.0F, -5.0F, 0.0F, List.of(new Box(0, 0, -4.0F, -8.0F, -3.5F, 8, 8, 7))),
		new Part("headwear", 0.0F, -5.0F, 0.0F, List.of(new Box(34, 0, -4.0F, -8.0F, -3.5F, 8, 8, 7, 0.3F))),
		new Part("nose", 0.0F, -5.0F, 0.0F, List.of(new Box(23, 0, -1.0F, -2.0F, -4.5F, 2, 2, 1))),
		new Part("left_arm", 3.0F, -4.5F, 0.0F, List.of(new Box(16, 15, -1.0F, -0.5F, -1.0F, 2, 5, 2))),
		new Part("right_arm", -3.0F, -4.5F, 0.0F, List.of(new Box(36, 15, -1.0F, -0.5F, -1.0F, 2, 5, 2))),
		leg(PILLAGER_LEG, true), leg(PILLAGER_LEG, false));

	/**
	 * The goblin of mangudai_enchant_goblin_model.jem. It is the pillager with long flat ears on the head and a small
	 * nose. The ears have no depth.
	 */
	private static final List<Part> GOBLIN = List.of(
		new Part("body", 0.0F, 0.0F, 0.0F, List.of(new Box(0, 15, -2.0F, -5.0F, -1.5F, 4, 5, 3))),
		new Part("bodywear", 0.0F, 0.0F, 0.0F, List.of(new Box(16, 22, -2.0F, -5.0F, -1.5F, 4, 6, 3, 0.2F))),
		new Part("head", 0.0F, -5.0F, 0.0F, List.of(new Box(0, 0, -4.0F, -8.0F, -3.5F, 8, 8, 7),
			new Box(4, 28, -8.0F, -5.0F, -0.5F, 4, 3, 0, "south"),
				new Box(0, 28, 4.0F, -5.0F, -0.5F, 4, 3, 0, "north"))),
		new Part("headwear", 0.0F, -5.0F, 0.0F, List.of(new Box(34, 0, -4.0F, -8.0F, -3.5F, 8, 8, 7, 0.3F, false, Box.BACK_ALL))),
		new Part("nose", 0.0F, -5.0F, 0.0F, List.of(new Box(23, 0, -0.5F, -2.0F, -5.5F, 1, 1, 2))),
		new Part("left_arm", 3.0F, -4.5F, 0.0F, List.of(new Box(16, 15, -1.0F, -0.5F, -1.0F, 2, 5, 2))),
		new Part("right_arm", -3.0F, -4.5F, 0.0F, List.of(new Box(36, 15, -1.0F, -0.5F, -1.0F, 2, 5, 2))),
		leg(GOBLIN_LEG, true), leg(GOBLIN_LEG, false));

	/** The baby zombie model of the game, which the baby drowned uses. The hips are at y 20 in that model. */
	private static final List<Part> DROWNED = drowned(0.0F);

	/** The outer layer of the baby drowned. It is the same model with its own texture and boxes grown by 0.25. */
	private static final List<Part> DROWNED_OUTER = drowned(0.25F);

	private RiderBoxes() {
	}

	private static List<Part> drowned(final float grow) {
		List<Part> parts = new ArrayList<>();
		parts.add(new Part("body", 0.0F, 0.0F, 0.0F, List.of(new Box(16, 16, -2.0F, -5.0F, -1.0F, 4, 5, 2, grow))));
		// The head has its own second box and does not use the grow of the layer.
		parts.add(new Part("head", 0.0F, -4.75F, 0.0F, List.of(new Box(3, 3, -3.0F, -6.25F, -3.0F, 6, 6, 6),
			new Box(35, 3, -3.0F, -6.15F, -3.0F, 6, 6, 6, 0.25F))));
		parts.add(new Part("left_arm", 3.0F, -4.5F, 0.0F, List.of(new Box(28, 16, -1.0F, -0.5F, -1.0F, 2, 5, 2, grow))));
		parts.add(new Part("right_arm", -3.0F, -4.5F, 0.0F, List.of(new Box(36, 16, -1.0F, -0.5F, -1.0F, 2, 5, 2, grow))));
		parts.add(leg(DROWNED_LEG, true, grow));
		parts.add(leg(DROWNED_LEG, false, grow));
		return List.copyOf(parts);
	}

	private static Part leg(final Leg leg, final boolean left) {
		return leg(leg, left, 0.0F);
	}

	/**
	 * A leg for the item model of a client without the mod. The item model cannot turn a box to the sitting pose. So the
	 * leg is a turned box that lies forward from the hips on the back of the wolf. The box has the texture size of the
	 * upright leg, see BoxModel.
	 */
	private static Part leg(final Leg leg, final boolean left, final float grow) {
		float half = leg.width() / 2.0F;
		return new Part(left ? "left_leg" : "right_leg", left ? 1.0F : -1.0F, 0.0F, 0.0F,
			List.of(new Box(left ? leg.leftU() : leg.rightU(), leg.texV(), -half, -leg.width(), -leg.length(),
				leg.width(), leg.length(), leg.width(), grow, true)));
	}

	/** The parts of the rider of a kind. A kind without a rider has the skeleton. */
	public static List<Part> parts(final MangudaiKind kind) {
		return switch (kind) {
			case CROSSBOW -> PILLAGER;
			case TRIDENT -> DROWNED;
			case SPEAR -> GOBLIN;
			default -> SKELETON;
		};
	}

	/**
	 * The parts of the rider of a kind for the item model of a client without the mod. The item model cannot pose an arm,
	 * so each arm is a flat box that points straight forward from the shoulder. The hands are at the end of the arms.
	 */
	public static List<Part> rigParts(final MangudaiKind kind, final boolean outer) {
		List<Part> parts = new ArrayList<>();
		for (Part part : outer ? outerParts(kind) : parts(kind)) {
			if (part.name().endsWith("_arm")) {
				Box box = part.boxes().get(0);
				// The corner is that of the turned box. Its texture size stays that of the upright arm.
				parts.add(new Part(part.name(), part.pivotX(), part.pivotY(), part.pivotZ(), List.of(new Box(box.texU(),
					box.texV(), box.x(), box.y(), -box.height(), box.width(), box.height(), box.depth(), box.grow(), true))));
			} else {
				parts.add(part);
			}
		}
		return parts;
	}

	/** The parts of the outer layer of the rider of a kind. It is empty for a rider without an outer layer. */
	public static List<Part> outerParts(final MangudaiKind kind) {
		return kind == MangudaiKind.TRIDENT ? DROWNED_OUTER : List.of();
	}

	/** The legs of the rider of a kind. */
	public static Leg leg(final MangudaiKind kind) {
		return switch (kind) {
			case CROSSBOW -> PILLAGER_LEG;
			case TRIDENT -> DROWNED_LEG;
			case SPEAR -> GOBLIN_LEG;
			default -> SKELETON_LEG;
		};
	}

	/** The height of the eyes of the rider of a kind above its hips, in pixels. */
	public static float eyeHeight(final MangudaiKind kind) {
		return kind == MangudaiKind.CROSSBOW || kind == MangudaiKind.SPEAR ? 9.0F : EYE_HEIGHT;
	}

	/** The name of the item definition and of the item model of the rider of a kind. */
	public static String modelName(final MangudaiKind kind) {
		return switch (kind) {
			case CROSSBOW -> "mangudai_rider_pillager";
			case TRIDENT -> "mangudai_rider_drowned";
			case SPEAR -> "mangudai_rider_goblin";
			default -> "mangudai_rider";
		};
	}
}
