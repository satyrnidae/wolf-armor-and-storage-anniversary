// The packs of the chest on the flanks of a wolf, from backpack_generic_model.bbmodel. The group backpack_right is the
// pack on the right of the wolf and backpack_left is the other. The origin of a group is the hinge of its pack and the
// turn about z of the group is the rest tilt. The model of the client, the item models and the display entities of the
// server read this class. It has no client classes.
package dev.satyrn.wolfarmor.world.entity;

import java.util.ArrayList;
import java.util.List;

public final class ChestParts {
	/** A box of a pack, with the corner relative to the hinge. */
	public record Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow) {
	}

	/** A pack. The hinge is in model pixels and the roll is the rest turn about z in radians. */
	public record Side(float pivotX, float pivotY, float pivotZ, float roll, List<Box> boxes) {
	}

	private static final BbModel MODEL = check(BbModel.load("backpack_generic_model"));
	private static final Side RIGHT = read(MODEL, "backpack_right");
	private static final Side LEFT = read(MODEL, "backpack_left");

	/** The width of the texture of a pack in pixels. */
	public static final int TEXTURE_WIDTH = group(MODEL, "backpack_right").cubes().getFirst().textureWidth();
	/** The height of the texture of a pack in pixels. */
	public static final int TEXTURE_HEIGHT = group(MODEL, "backpack_right").cubes().getFirst().textureHeight();

	private ChestParts() {
	}

	public static Side side(final boolean left) {
		return left ? LEFT : RIGHT;
	}

	/** Stops if the model breaks a rule of the chest. The message names the rule. */
	static BbModel check(final BbModel model) {
		if (model.groups().stream().anyMatch(g -> !g.reference())) {
			throw new IllegalStateException("Each cube of the chest model must be in the group wolf.");
		}
		List<BbModel.Cube> cubes = new ArrayList<>();
		for (String name : List.of("backpack_right", "backpack_left")) {
			BbModel.Group group = group(model, name);
			if (group.hasGroups()) {
				throw new IllegalStateException("The group " + name + " cannot have a group in it.");
			}
			if (group.cubes().isEmpty()) {
				throw new IllegalStateException("The group " + name + " has no cube.");
			}
			cubes.addAll(group.cubes());
		}
		BbModel.Cube first = cubes.getFirst();
		for (BbModel.Cube cube : cubes) {
			cube.checkBox();
			if (!cube.texture().endsWith("chest.png")) {
				throw new IllegalStateException("The cube " + cube.name() + " must use a chest texture.");
			}
			if (cube.textureWidth() != first.textureWidth() || cube.textureHeight() != first.textureHeight()) {
				throw new IllegalStateException("All chest textures of the packs must have one size.");
			}
		}
		return model;
	}

	private static BbModel.Group group(final BbModel model, final String name) {
		List<BbModel.Group> found = model.groups().stream().filter(g -> g.name().equals(name)).toList();
		if (found.size() != 1) {
			throw new IllegalStateException("The chest model must have 1 group " + name + ", not " + found.size() + ".");
		}
		return found.getFirst();
	}

	static Side read(final BbModel model, final String name) {
		BbModel.Group group = group(model, name);
		float[] pivot = BbModel.point(group.origin());
		float[] turn = BbModel.turn(group.rotation());
		if (turn[0] != 0.0F || turn[1] != 0.0F) {
			throw new IllegalStateException("The group " + name + " can turn about z only.");
		}
		List<Box> boxes = group.cubes().stream().map(cube -> {
			if (cube.turned()) {
				throw new IllegalStateException("The cube " + cube.name() + " of the chest cannot turn. Turn its group.");
			}
			float[] corner = cube.corner(group.origin());
			return new Box(cube.texU(), cube.texV(), corner[0], corner[1], corner[2], cube.pixels(0), cube.pixels(1),
				cube.pixels(2), cube.inflate());
		}).toList();
		return new Side(pivot[0], pivot[1], pivot[2], (float) Math.toRadians(turn[2]), boxes);
	}
}
