// Reads a Blockbench model from the models folder of the jar. The bbmodel files are the source of the model layouts. A
// modeler edits them in Blockbench, and the next build uses the change. The group "wolf" is the reference wolf of the
// modeler. A group in its tree has the reference mark, so a reader can leave it out. The chest packs are in that tree,
// and ChestParts takes them by name. A group outside of that tree cannot have a group in it. The reader takes cubes
// only. It has no client classes. A model that breaks a rule of a reader stops the build with a message that names the
// rule.
//
// Blockbench has y up and x mirrored against the frame of an entity model. The convert methods flip the sign of x, y
// and of the turns about x and y, and they count y from 24 pixels. This is the rule of the modded entity export.
package dev.satyrn.wolfarmor.world.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A model. The list has one group with an empty name for each cube that has no group. */
public record BbModel(String name, List<Group> groups) {
	/** The group of the reference wolf. */
	private static final String REFERENCE = "wolf";

	/**
	 * A group of cubes. The origin and the rotation are in the frame of Blockbench. reference is true for the reference
	 * wolf and for each group in it. hasGroups is true if the group has a group in it.
	 */
	public record Group(String name, float[] origin, float[] rotation, List<Cube> cubes, boolean reference,
		boolean hasGroups, Map<String, Move> animations) {
		/** A group with no animation. */
		public Group(final String name, final float[] origin, final float[] rotation, final List<Cube> cubes,
			final boolean reference, final boolean hasGroups) {
			this(name, origin, rotation, cubes, reference, hasGroups, Map.of());
		}
	}

	/**
	 * The last pose of a group in an animation, in the frame of Blockbench. The rotation adds to the rotation of the
	 * group. The position moves the group.
	 */
	public record Move(float[] rotation, float[] position) {
	}

	/**
	 * A cube in the frame of Blockbench. The rotation is in degrees about the origin. faces has the texture area u0,
	 * v0, u1, v1 of each face. texture is the name of the image of the faces, or null if they have none.
	 */
	public record Cube(String name, float[] from, float[] to, float[] origin, float[] rotation, int texU, int texV,
		float inflate, Map<String, float[]> faces, String texture, int textureWidth, int textureHeight, boolean boxUv,
		boolean mirrored) {

		/** The size along an axis, 0 for x, 1 for y and 2 for z. */
		public float size(final int axis) {
			return this.to[axis] - this.from[axis];
		}

		/** The size along an axis of a cube with a box texture. It must be a whole number of pixels. */
		public int pixels(final int axis) {
			int pixels = Math.round(this.size(axis));
			if (Math.abs(this.size(axis) - pixels) > 0.001F) {
				throw new IllegalStateException("The size of the cube " + this.name + " is not a whole number.");
			}
			return pixels;
		}

		/** Stops if the cube is not a box that the game can draw from a box texture. */
		public void checkBox() {
			if (!this.boxUv) {
				throw new IllegalStateException("The cube " + this.name + " must use box UV.");
			}
			if (this.mirrored) {
				throw new IllegalStateException("The cube " + this.name + " cannot mirror its UV.");
			}
			if (this.texture == null) {
				throw new IllegalStateException("The cube " + this.name + " has no texture.");
			}
			for (int axis = 0; axis < 3; axis++) {
				this.pixels(axis);
			}
		}

		/** The low corner in the model frame, relative to a pivot in the frame of Blockbench. */
		public float[] corner(final float[] pivot) {
			return new float[] {pivot[0] - this.to[0], pivot[1] - this.to[1], this.from[2] - pivot[2]};
		}

		public boolean turned() {
			return this.rotation[0] != 0.0F || this.rotation[1] != 0.0F || this.rotation[2] != 0.0F;
		}
	}

	/** A point of Blockbench in the model frame. */
	public static float[] point(final float[] point) {
		return new float[] {-point[0], 24.0F - point[1], point[2]};
	}

	/** A turn in degrees of Blockbench in the model frame. */
	public static float[] turn(final float[] turn) {
		return new float[] {-turn[0], -turn[1], turn[2]};
	}

	/** Reads a file of the models folder. The name has no extension. */
	public static BbModel load(final String name) {
		String path = "/models/" + name + ".bbmodel";
		try (InputStream in = BbModel.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("The jar has no model " + path);
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				return read(name, JsonParser.parseReader(reader).getAsJsonObject());
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static BbModel read(final String name, final JsonObject json) {
		Map<String, JsonObject> elements = byUuid(json.getAsJsonArray("elements"));
		Map<String, JsonObject> groupData = byUuid(json.getAsJsonArray("groups"));
		JsonArray textures = json.getAsJsonArray("textures");
		boolean boxUv = json.has("meta") && json.getAsJsonObject("meta").has("box_uv")
			&& json.getAsJsonObject("meta").get("box_uv").getAsBoolean();
		List<Group> groups = new ArrayList<>();
		for (JsonElement node : json.getAsJsonArray("outliner")) {
			if (node.isJsonPrimitive()) {
				Cube cube = cube(elements.get(node.getAsString()), textures, boxUv);
				groups.add(new Group("", new float[3], new float[3], List.of(cube), false, false));
			} else {
				group(node.getAsJsonObject(), false, elements, groupData, textures, boxUv, json.getAsJsonArray("animations"),
					groups);
			}
		}
		return new BbModel(name, List.copyOf(groups));
	}

	private static void group(final JsonObject node, final boolean inReference, final Map<String, JsonObject> elements,
		final Map<String, JsonObject> groupData, final JsonArray textures, final boolean boxUv, final JsonArray animations,
		final List<Group> groups) {
		// Format 5 keeps the data of a group apart from the outliner. Older formats keep it in the outliner.
		JsonObject data = groupData.getOrDefault(node.get("uuid").getAsString(), node);
		String name = data.get("name").getAsString();
		boolean reference = inReference || name.equals(REFERENCE);
		List<Cube> cubes = new ArrayList<>();
		boolean hasGroups = false;
		for (JsonElement child : node.getAsJsonArray("children")) {
			if (child.isJsonPrimitive()) {
				cubes.add(cube(elements.get(child.getAsString()), textures, boxUv));
			} else if (reference) {
				hasGroups = true;
				group(child.getAsJsonObject(), true, elements, groupData, textures, boxUv, animations, groups);
			} else {
				throw new IllegalStateException("The group " + name + " cannot have a group in it.");
			}
		}
		groups.add(new Group(name, numbers(data, "origin", 3), numbers(data, "rotation", 3), List.copyOf(cubes), reference,
			hasGroups, moves(node.get("uuid").getAsString(), animations)));
	}

	/** The last pose of a group in each animation that moves it. The key is the name of the animation. */
	private static Map<String, Move> moves(final String uuid, final JsonArray animations) {
		Map<String, Move> moves = new HashMap<>();
		if (animations != null) {
			for (JsonElement element : animations) {
				JsonObject animation = element.getAsJsonObject();
				JsonObject animators = animation.getAsJsonObject("animators");
				if (animators != null && animators.has(uuid) && animators.getAsJsonObject(uuid).has("keyframes")) {
					JsonArray keyframes = animators.getAsJsonObject(uuid).getAsJsonArray("keyframes");
					moves.put(animation.get("name").getAsString(),
						new Move(last(keyframes, "rotation"), last(keyframes, "position")));
				}
			}
		}
		return Map.copyOf(moves);
	}

	/** The values of the latest keyframe of a channel, or zeros. */
	private static float[] last(final JsonArray keyframes, final String channel) {
		float[] values = new float[3];
		float latest = -1.0F;
		for (JsonElement element : keyframes) {
			JsonObject keyframe = element.getAsJsonObject();
			if (keyframe.get("channel").getAsString().equals(channel) && keyframe.get("time").getAsFloat() > latest) {
				latest = keyframe.get("time").getAsFloat();
				JsonObject point = keyframe.getAsJsonArray("data_points").get(0).getAsJsonObject();
				values = new float[] {Float.parseFloat(point.get("x").getAsString()),
					Float.parseFloat(point.get("y").getAsString()), Float.parseFloat(point.get("z").getAsString())};
			}
		}
		return values;
	}

	private static Map<String, JsonObject> byUuid(final JsonArray array) {
		Map<String, JsonObject> map = new HashMap<>();
		if (array != null) {
			for (JsonElement element : array) {
				map.put(element.getAsJsonObject().get("uuid").getAsString(), element.getAsJsonObject());
			}
		}
		return map;
	}

	private static Cube cube(final JsonObject element, final JsonArray textures, final boolean modelBoxUv) {
		String name = element.get("name").getAsString();
		if (element.has("type") && !element.get("type").getAsString().equals("cube")) {
			throw new IllegalStateException("The element " + name + " is not a cube. A model can have cubes only.");
		}
		Map<String, float[]> faces = new HashMap<>();
		int texture = -1;
		for (Map.Entry<String, JsonElement> face : element.getAsJsonObject("faces").entrySet()) {
			JsonObject data = face.getValue().getAsJsonObject();
			faces.put(face.getKey(), numbers(data, "uv", 4));
			if (data.has("texture") && !data.get("texture").isJsonNull()) {
				texture = data.get("texture").getAsInt();
			}
		}
		// A cube with no texture takes the size of the first texture.
		JsonObject image = textures.get(Math.max(texture, 0)).getAsJsonObject();
		float[] uv = numbers(element, "uv_offset", 2);
		return new Cube(name, numbers(element, "from", 3), numbers(element, "to", 3), numbers(element, "origin", 3),
			numbers(element, "rotation", 3), Math.round(uv[0]), Math.round(uv[1]),
			element.has("inflate") ? element.get("inflate").getAsFloat() : 0.0F, Map.copyOf(faces),
			texture < 0 ? null : image.get("name").getAsString(), image.get("uv_width").getAsInt(),
			image.get("uv_height").getAsInt(), element.has("box_uv") ? element.get("box_uv").getAsBoolean() : modelBoxUv,
			element.has("mirror_uv") && element.get("mirror_uv").getAsBoolean());
	}

	/** Some numbers of a field. Blockbench leaves out a field that has only zeros. */
	private static float[] numbers(final JsonObject object, final String key, final int count) {
		float[] numbers = new float[count];
		if (object.has(key)) {
			JsonArray array = object.getAsJsonArray(key);
			for (int i = 0; i < count; i++) {
				numbers[i] = array.get(i).getAsFloat();
			}
		}
		return numbers;
	}
}
