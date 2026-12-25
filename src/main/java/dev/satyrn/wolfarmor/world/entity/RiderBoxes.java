// The boxes of the Mangudai riders. Each weapon has its own rider. A bow has a baby skeleton, a crossbow has a baby
// pillager, a spear has a goblin and a trident has a baby drowned. The riders come from the bbmodel files in
// models/mangudai_riders, except the drowned, which follows the baby zombie model of the game. A rider model is a
// standing humanoid with the groups head, body, left_arm, right_arm, left_leg and right_leg. An arm group may also be
// named left_hand or right_hand. The boxes here are in model pixels in the frame of an entity model. In that frame, y
// is down and the front is -z. The origin is the middle of the hips, at the height of the leg pivots. The client model
// and the datagen of the item model for clients without the mod both read this class, so they cannot differ.
package dev.satyrn.wolfarmor.world.entity;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RiderBoxes {
	/** The size of the textures of all riders in pixels. */
	public static final int TEXTURE_SIZE = 64;

	/** The height of the eyes above the hips of the skeleton, in pixels. */
	public static final float EYE_HEIGHT = 8.0F;

	/** The groups that each rider model has, in the order of the parts. */
	private static final List<String> GROUPS = List.of("body", "head", "left_arm", "right_arm", "left_leg", "right_leg");

	/**
	 * A box. The corner is relative to the pivot of its part. The grow is the inflation of the box on every side. A
	 * turned box is a limb that lies forward, for the item model of a client without the mod.
	 */
	public record Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow,
		boolean turned) {
		public Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow) {
			this(texU, texV, x, y, z, width, height, depth, grow, false);
		}
	}

	/** A part of the model with its pivot and its boxes. */
	public record Part(String name, float pivotX, float pivotY, float pivotZ, List<Box> boxes) {
	}

	private static final List<Part> SKELETON = read(BbModel.load("mangudai_riders/baby_skeleton"));
	private static final List<Part> PILLAGER = read(BbModel.load("mangudai_riders/baby_pillager"));
	private static final List<Part> GOBLIN = read(BbModel.load("mangudai_riders/goblin"));

	/** The baby zombie model of the game, which the baby drowned uses. The hips are at y 20 in that model. */
	private static final List<Part> DROWNED = drowned(0.0F);

	/** The outer layer of the baby drowned. It is the same model with its own texture and boxes grown by 0.25. */
	private static final List<Part> DROWNED_OUTER = drowned(0.25F);

	private RiderBoxes() {
	}

	/** The parts of a rider model. Stops if the model breaks a rule of a rider. The message names the rule. */
	static List<Part> read(final BbModel model) {
		Map<String, BbModel.Group> groups = new LinkedHashMap<>();
		for (BbModel.Group group : model.groups()) {
			if (group.reference()) {
				continue;
			}
			String name = group.name().replace("_hand", "_arm");
			if (!GROUPS.contains(name)) {
				throw new IllegalStateException("The rider " + model.name() + " can have cubes in the groups " + GROUPS
					+ " only, not in \"" + group.name() + "\".");
			}
			if (groups.put(name, group) != null) {
				throw new IllegalStateException("The rider " + model.name() + " has 2 groups " + name + ".");
			}
		}
		for (String name : GROUPS) {
			if (!groups.containsKey(name) || groups.get(name).cubes().isEmpty()) {
				throw new IllegalStateException("The rider " + model.name() + " needs a group " + name + " with a cube.");
			}
		}
		// The legs turn about the hips, so the pivot of a leg gives the height of the hips.
		float hips = groups.get("left_leg").origin()[1];
		return GROUPS.stream().map(name -> part(name, groups.get(name), hips)).toList();
	}

	private static Part part(final String name, final BbModel.Group group, final float hips) {
		if (group.rotation()[0] != 0.0F || group.rotation()[1] != 0.0F || group.rotation()[2] != 0.0F) {
			throw new IllegalStateException("The group " + group.name() + " of a rider cannot turn. The game poses it.");
		}
		List<Box> boxes = group.cubes().stream().map(cube -> {
			cube.checkBox();
			if (cube.turned()) {
				throw new IllegalStateException("The cube " + cube.name() + " of a rider cannot turn.");
			}
			if (cube.textureWidth() != TEXTURE_SIZE || cube.textureHeight() != TEXTURE_SIZE) {
				throw new IllegalStateException("The texture of the cube " + cube.name() + " must be " + TEXTURE_SIZE + " by "
					+ TEXTURE_SIZE + " pixels.");
			}
			float[] corner = cube.corner(group.origin());
			return new Box(cube.texU(), cube.texV(), corner[0], corner[1], corner[2], cube.pixels(0), cube.pixels(1),
				cube.pixels(2), cube.inflate());
		}).toList();
		return new Part(name, -group.origin()[0], hips - group.origin()[1], group.origin()[2], boxes);
	}

	private static List<Part> drowned(final float grow) {
		return List.of(
			new Part("body", 0.0F, 0.0F, 0.0F, List.of(new Box(16, 16, -2.0F, -5.0F, -1.0F, 4, 5, 2, grow))),
			// The head has its own second box and does not use the grow of the layer.
			new Part("head", 0.0F, -4.75F, 0.0F, List.of(new Box(3, 3, -3.0F, -6.25F, -3.0F, 6, 6, 6, 0.0F),
				new Box(35, 3, -3.0F, -6.15F, -3.0F, 6, 6, 6, 0.25F))),
			new Part("left_arm", 3.0F, -4.5F, 0.0F, List.of(new Box(28, 16, -1.0F, -0.5F, -1.0F, 2, 5, 2, grow))),
			new Part("right_arm", -3.0F, -4.5F, 0.0F, List.of(new Box(36, 16, -1.0F, -0.5F, -1.0F, 2, 5, 2, grow))),
			new Part("left_leg", 1.0F, 0.0F, 0.0F, List.of(new Box(0, 16, -1.0F, 0.0F, -1.0F, 2, 4, 2, grow))),
			new Part("right_leg", -1.0F, 0.0F, 0.0F, List.of(new Box(8, 16, -1.0F, 0.0F, -1.0F, 2, 4, 2, grow))));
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
	 * The parts of the rider of a kind for the item model of a client without the mod. The item model cannot pose a
	 * limb. So each arm is a box that points straight forward from the shoulder, and each leg is a box that lies
	 * forward from the hips on the back of the wolf. A turned box keeps the texture size of the upright limb, see
	 * BoxModel.
	 */
	public static List<Part> rigParts(final MangudaiKind kind, final boolean outer) {
		List<Part> parts = new ArrayList<>();
		for (Part part : outer ? outerParts(kind) : parts(kind)) {
			boolean arm = part.name().endsWith("_arm");
			if (arm || part.name().endsWith("_leg")) {
				parts.add(new Part(part.name(), part.pivotX(), part.pivotY(), part.pivotZ(), part.boxes().stream()
					.map(box -> new Box(box.texU(), box.texV(), box.x(), arm ? box.y() : -box.depth(), -box.height(), box.width(),
						box.height(), box.depth(), box.grow(), true))
					.toList()));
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
