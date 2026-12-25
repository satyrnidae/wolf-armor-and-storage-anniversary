// The parts of the quiver, from quiver_generic_model.bbmodel. The model of the client and the item models of the
// clients without the mod both come from this table, so both look the same. A top level cube is a box, such as the
// strap. A cube of the group "quiver" is a box too. The animation when_rider moves groups out of the way of a Mangudai
// rider or a shield. A group whose name starts with "arrow" is one arrow, and its cubes are planes. The number of these
// groups is the number of arrows that the game shows at most. A model can have 1 to 64 of them. The name of a plane
// starts with shaft, tip or back. The turn of a group is added to the pose of each plane. A pose is the offset in model
// pixels and the turn in degrees about x, y and z of the part. A box is the corner of the box in the frame of the part,
// before the scale of a plane. The class has no client classes, so the server can use it.
package dev.satyrn.wolfarmor.world.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class QuiverParts {
	/** The kind of a part. A plane is a shaft, a tip or a back. */
	public enum Kind {
		BOX, SHAFT, TIP, BACK
	}

	/** The look of the arrows. It sets the textures of the shafts, the fletching and the tips. */
	public enum Style {
		ARROW, SPECTRAL, TIPPED;

		public static Style of(ItemStack ammo) {
			return ammo.is(Items.SPECTRAL_ARROW) ? SPECTRAL : ammo.is(Items.TIPPED_ARROW) ? TIPPED : ARROW;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * One part. group is the name of the arrow, or an empty string for a box. The size is in texture pixels, and the
	 * scale turns it into model pixels. southU is the texture column of the south face, which differs from texU on a
	 * shaft.
	 */
	public record Part(String name, String group, Kind kind, int texU, int texV, int southU, int width, int height,
		int depth, float x, float y, float z, float scaleX, float scaleY, float scaleZ, float px, float py, float pz,
		float rx, float ry, float rz) {

		private Part named(String name) {
			return new Part(name, this.group, this.kind, this.texU, this.texV, this.southU, this.width, this.height, this.depth,
				this.x, this.y, this.z, this.scaleX, this.scaleY, this.scaleZ, this.px, this.py, this.pz, this.rx, this.ry,
				this.rz);
		}
	}

	/** The largest number of arrow groups of a model. */
	public static final int MAX_ARROWS = 64;

	/** The group of boxes. It lets the animation move the body of the quiver. */
	private static final String BOX_GROUP = "quiver";
	private static final String RIDER_ANIMATION = "when_rider";

	private static final BbModel MODEL = check(BbModel.load("quiver_generic_model"));

	/** The arrows, in the order of the numbers in their names, which is the order that the quiver shows them. */
	public static final List<String> ARROWS = arrows(MODEL);

	public static final List<Part> ALL = parts(MODEL);

	/** The parts for a rider or a shield. Same names and order as ALL, with the poses of the animation when_rider. */
	public static final List<Part> ASIDE = parts(MODEL, RIDER_ANIMATION);

	/** The parts of the quiver. aside is true if a rider or a shield is on the back. */
	public static List<Part> of(boolean aside) {
		return aside ? ASIDE : ALL;
	}

	/** The width of the quiver texture in pixels. */
	public static final int TEXTURE_WIDTH = texture(false).textureWidth();
	/** The height of the quiver texture in pixels. */
	public static final int TEXTURE_HEIGHT = texture(false).textureHeight();
	/** The width of the arrow textures in pixels. */
	public static final int ARROW_TEXTURE_WIDTH = texture(true).textureWidth();
	/** The height of the arrow textures in pixels. */
	public static final int ARROW_TEXTURE_HEIGHT = texture(true).textureHeight();

	private static BbModel.Cube texture(boolean arrow) {
		return groups(MODEL).filter(g -> isBox(g) != arrow).findFirst().orElseThrow().cubes().getFirst();
	}

	/** The groups and the top level cubes of the quiver, without the reference wolf. */
	private static Stream<BbModel.Group> groups(BbModel model) {
		return model.groups().stream().filter(g -> !g.reference());
	}

	private static boolean isBox(BbModel.Group group) {
		return group.name().isEmpty() || group.name().equals(BOX_GROUP);
	}

	static List<String> arrows(BbModel model) {
		return groups(model).filter(g -> !isBox(g)).map(BbModel.Group::name)
			.sorted(Comparator.comparingLong(QuiverParts::number).thenComparing(Comparator.naturalOrder())).toList();
	}

	/** The number at the end of a name, so arrow_2 comes before arrow_10. A name with no number gives 0. */
	private static long number(String name) {
		int start = name.length();
		while (start > 0 && name.length() - start < 18 && Character.isDigit(name.charAt(start - 1))) {
			start--;
		}
		return start == name.length() ? 0L : Long.parseLong(name.substring(start));
	}

	/** Stops if the model breaks a rule of the quiver. The message names the rule. */
	static BbModel check(BbModel model) {
		List<String> arrows = arrows(model);
		if (arrows.isEmpty() || arrows.size() > MAX_ARROWS || arrows.stream().distinct().count() != arrows.size()
			|| !arrows.stream().allMatch(n -> n.startsWith("arrow"))) {
			throw new IllegalStateException(
				"The quiver model needs 1 to " + MAX_ARROWS
					+ " groups with different names that start with arrow. It has " + arrows + ".");
		}
		List<BbModel.Cube> boxes = groups(model).filter(QuiverParts::isBox).flatMap(g -> g.cubes().stream()).toList();
		if (boxes.isEmpty()) {
			throw new IllegalStateException("The quiver model needs a cube outside of all groups, for the quiver.");
		}
		for (BbModel.Cube cube : boxes) {
			cube.checkBox();
			if (cube.inflate() != 0.0F) {
				throw new IllegalStateException("The cube " + cube.name() + " of the quiver cannot have an inflate value.");
			}
			sameSize(cube, boxes.getFirst());
		}
		BbModel.Cube firstPlane = null;
		for (BbModel.Group group : groups(model).filter(g -> !isBox(g)).toList()) {
			if (group.cubes().isEmpty()) {
				throw new IllegalStateException("The group " + group.name() + " has no cube.");
			}
			for (BbModel.Cube cube : group.cubes()) {
				firstPlane = firstPlane == null ? cube : firstPlane;
				checkPlane(cube);
				sameSize(cube, firstPlane);
			}
		}
		return model;
	}

	private static void sameSize(BbModel.Cube cube, BbModel.Cube other) {
		if (cube.textureWidth() != other.textureWidth() || cube.textureHeight() != other.textureHeight()) {
			throw new IllegalStateException("The texture of the cube " + cube.name() + " has a different size.");
		}
	}

	/** A shaft and a tip are flat along z. A back is flat along x. */
	private static void checkPlane(BbModel.Cube cube) {
		boolean back = cube.name().startsWith("back");
		if (!back && !cube.name().startsWith("shaft") && !cube.name().startsWith("tip")) {
			throw new IllegalStateException("The name of the plane " + cube.name() + " must start with shaft, tip or back.");
		}
		if (cube.texture() == null) {
			throw new IllegalStateException("The plane " + cube.name() + " has no texture.");
		}
		if (cube.size(back ? 0 : 2) != 0.0F || cube.size(back ? 2 : 0) == 0.0F || cube.size(1) == 0.0F) {
			throw new IllegalStateException("The plane " + cube.name() + " must be flat along " + (back ? "x" : "z") + ".");
		}
		for (String side : back ? List.of("east") : List.of("north", "south")) {
			float[] face = cube.faces().get(side);
			if (face == null || Math.round(Math.abs(face[2] - face[0])) == 0 || Math.round(Math.abs(face[3] - face[1])) == 0) {
				throw new IllegalStateException("The plane " + cube.name() + " needs a picture on its " + side + " face.");
			}
		}
	}

	/** The parts of a model that passed the check. Each part has its own name. */
	static List<Part> parts(BbModel model) {
		return parts(model, "");
	}

	/** The parts in the last pose of an animation. A group that the animation does not move keeps its pose. */
	static List<Part> parts(BbModel model, String animation) {
		List<Part> parts = new ArrayList<>();
		Set<String> names = new HashSet<>(arrows(model));
		groups(model).forEach(group -> {
			for (BbModel.Cube cube : group.cubes()) {
				Part part = turned(isBox(group) ? box(cube) : plane(group.name(), cube), group, group.animations().get(animation));
				String name = part.name();
				for (int i = 2; !names.add(name); i++) {
					name = part.name() + "_" + i;
				}
				parts.add(part.named(name));
			}
		});
		return List.copyOf(parts);
	}

	/**
	 * The part with the turn of its group about the origin of the group added to its pose. A move of an animation adds
	 * to the turn and then shifts the part. move is null for the rest pose.
	 */
	private static Part turned(Part part, BbModel.Group group, BbModel.Move move) {
		float[] sum = group.rotation().clone();
		float[] shift = new float[3];
		if (move != null) {
			for (int i = 0; i < 3; i++) {
				sum[i] += move.rotation()[i];
			}
			// x and y flip, as in BbModel.point.
			shift = new float[] {-move.position()[0], -move.position()[1], move.position()[2]};
		}
		float[] turn = BbModel.turn(sum);
		if (move == null && turn[0] == 0.0F && turn[1] == 0.0F && turn[2] == 0.0F) {
			return part;
		}
		float[] pivot = BbModel.point(group.origin());
		Matrix3f rotation = rotation(turn[0], turn[1], turn[2]);
		Vector3f offset = rotation.transform(new Vector3f(part.px - pivot[0], part.py - pivot[1], part.pz - pivot[2]))
			.add(pivot[0], pivot[1], pivot[2])
			.add(shift[0], shift[1], shift[2]);
		Vector3f angles = rotation.mul(rotation(part.rx, part.ry, part.rz)).getEulerAnglesZYX(new Vector3f())
			.mul((float) (180.0D / Math.PI));
		return new Part(part.name, part.group, part.kind, part.texU, part.texV, part.southU, part.width, part.height,
			part.depth, part.x, part.y, part.z, part.scaleX, part.scaleY, part.scaleZ, offset.x, offset.y, offset.z, angles.x,
			angles.y, angles.z);
	}

	/** A turn in degrees about x, y and z, in the order of a model part. */
	private static Matrix3f rotation(float x, float y, float z) {
		float radians = (float) (Math.PI / 180.0D);
		return new Matrix3f().rotationZYX(z * radians, y * radians, x * radians);
	}

	private static Part box(BbModel.Cube cube) {
		return part(cube.name(), "", Kind.BOX, cube, cube.texU(), cube.texV(), cube.texU(), cube.pixels(0), cube.pixels(1),
			cube.pixels(2), 1.0F, 1.0F, 1.0F);
	}

	/**
	 * A plane has its own picture area on each of its 2 faces. The size of the area sets the size in texture pixels.
	 */
	private static Part plane(String group, BbModel.Cube cube) {
		Kind kind = cube.name().startsWith("shaft") ? Kind.SHAFT : cube.name().startsWith("tip") ? Kind.TIP : Kind.BACK;
		float[] face = cube.faces().get(kind == Kind.BACK ? "east" : "north");
		int across = Math.round(Math.abs(face[2] - face[0]));
		int height = Math.round(Math.abs(face[3] - face[1]));
		int width = kind == Kind.BACK ? 0 : across;
		int depth = kind == Kind.BACK ? across : 0;
		// A box texture has the north face after a strip of the depth, and the east face after that strip too.
		int texU = Math.round(face[0]);
		int texV = Math.round(face[1]) - depth;
		int southU = kind == Kind.BACK ? texU : Math.round(cube.faces().get("south")[0]) - width;
		String name = group + "_" + cube.name().replace("_cross", "");
		return part(name, group, kind, cube, texU, texV, southU, width, height, depth,
			width == 0 ? 1.0F : cube.size(0) / width, cube.size(1) / height, depth == 0 ? 1.0F : cube.size(2) / depth);
	}

	private static Part part(String name, String group, Kind kind, BbModel.Cube cube, int texU, int texV, int southU,
		int width, int height, int depth, float scaleX, float scaleY, float scaleZ) {
		float[] corner = cube.corner(cube.origin());
		float[] offset = BbModel.point(cube.origin());
		float[] turn = BbModel.turn(cube.rotation());
		return new Part(name, group, kind, texU, texV, southU, width, height, depth, corner[0] / scaleX,
			corner[1] / scaleY, corner[2] / scaleZ, scaleX, scaleY, scaleZ, offset[0], offset[1], offset[2], turn[0], turn[1],
			turn[2]);
	}

	/**
	 * The name of the item model and the item definition of a quiver, in the namespace wolfarmor. One model has the
	 * body, the strap and the arrows. A quiver that is moved aside has its own models. The count is the number of arrows, from 0
	 * to the size of ARROWS. A quiver with no arrows has the same model for each style.
	 */
	public static String modelName(Style style, int count, boolean aside) {
		String base = aside ? "wolf_quiver_side_" : "wolf_quiver_";
		return count <= 0 ? base + "0" : base + style.id() + "_" + count;
	}

	private QuiverParts() {
	}

	/**
	 * The transformation of the quiver in the frame of the model parts of the wolf. The quiver follows the body of the
	 * wolf. The item model has the pose of each part inside it.
	 */
	public static Matrix4f frame(boolean sitting) {
		return ItemPlacement.quiverPart(sitting, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
	}

	/**
	 * The place of a potion particle of a quiver of tipped arrows, from the position of the wolf and its body yaw in
	 * degrees. The client and the server both use it. The quiver lies on the back, a little forward of the middle. A
	 * rider or a shield moves it to the left side.
	 */
	public static Vec3 particleAt(Vec3 wolf, float bodyYaw, boolean sitting, boolean aside, RandomSource random) {
		double yaw = Math.toRadians(bodyYaw);
		double height = sitting ? 0.65D : 0.85D;
		double forward = aside ? 0.2D : 0.1D;
		double left = aside ? 0.34D : 0.0D;
		double x = wolf.x - Math.sin(yaw) * forward + Math.cos(yaw) * left;
		double z = wolf.z + Math.cos(yaw) * forward + Math.sin(yaw) * left;
		return new Vec3(x + (random.nextDouble() - 0.5D) * 0.2D, wolf.y + height + random.nextDouble() * 0.15D,
			z + (random.nextDouble() - 0.5D) * 0.2D);
	}
}
