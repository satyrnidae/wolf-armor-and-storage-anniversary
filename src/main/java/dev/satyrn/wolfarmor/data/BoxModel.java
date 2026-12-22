// Writes the item model of a box from an entity model. An entity model gives each box a texture offset and the faces
// get their pictures by a fixed rule. An item model needs a picture area for each face. This class finds the areas, so
// the box looks the same in both. The model keeps the frame of the entity part. The item model gets the box coordinates
// plus 8, because the game draws an item model around its middle. The axes do not change. The placement matrix of the
// display entity does the rest, see ItemPlacement.chestPack.
package dev.satyrn.wolfarmor.data;

import static dev.satyrn.wolfarmor.data.ArmorTiers.array;
import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;

public final class BoxModel {
	/** A box of an entity model: texture offset, corner and size in model pixels. */
	public record Box(int texU, int texV, float x, float y, float z, int width, int height, int depth, float grow,
		boolean turned, String backface) {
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

		/** The size of the box in the model. A turned limb lies along z, so its height and depth change places. */
		float sizeY() {
			return this.turned ? this.depth : this.height;
		}

		float sizeZ() {
			return this.turned ? this.height : this.depth;
		}
	}

	/**
	 * The corners of the box as 3 letters for x, y and z. n is the minimum and x is the maximum.
	 * The entity model names them t0 to t3 (z minimum) and l0 to l3 (z maximum).
	 */
	private static final String[] ENTITY_CORNERS = {"nnn", "xnn", "xxn", "nxn", "nnx", "xnx", "xxx", "nxx"};

	private static final Map<String, int[]> ENTITY_FACES = Map.of(
		"down", new int[] {5, 4, 0, 1},
		"up", new int[] {2, 3, 7, 6},
		"west", new int[] {0, 4, 7, 3},
		"north", new int[] {1, 0, 3, 2},
		"east", new int[] {5, 1, 2, 6},
		"south", new int[] {4, 5, 6, 7});

	/** The corners of each face of an item model, in the order of the vertices of the face. */
	private static final Map<String, String[]> ITEM_FACES = Map.of(
		"down", new String[] {"nnx", "nnn", "xnn", "xnx"},
		"up", new String[] {"nxn", "nxx", "xxx", "xxn"},
		"north", new String[] {"xxn", "xnn", "nnn", "nxn"},
		"south", new String[] {"nxx", "nnx", "xnx", "xxx"},
		"west", new String[] {"nxn", "nnn", "nnx", "nxx"},
		"east", new String[] {"xxx", "xnx", "xnn", "xxn"});

	private BoxModel() {
	}

	/** The picture area of a face of the entity model: u0, v0, u1, v1 in texture pixels. */
	private static float[] area(final String face, final Box box) {
		float u0 = box.texU();
		float u1 = box.texU() + box.depth();
		float u2 = box.texU() + box.depth() + box.width();
		float u22 = box.texU() + box.depth() + 2 * box.width();
		float u3 = box.texU() + box.depth() + box.width() + box.depth();
		float u4 = u3 + box.width();
		float v0 = box.texV();
		float v1 = box.texV() + box.depth();
		float v2 = box.texV() + box.depth() + box.height();
		return switch (face) {
			case "down" -> new float[] {u1, v0, u2, v1};
			case "up" -> new float[] {u2, v1, u22, v0};
			case "west" -> new float[] {u0, v1, u1, v2};
			case "north" -> new float[] {u1, v1, u2, v2};
			case "east" -> new float[] {u2, v1, u3, v2};
			default -> new float[] {u3, v1, u4, v2};
		};
	}

	/** The texture position of a corner of a face in the entity model. */
	private static float[] entityUv(final String face, final String corner, final Box box) {
		int[] corners = ENTITY_FACES.get(face);
		float[] a = area(face, box);
		for (int i = 0; i < 4; i++) {
			if (ENTITY_CORNERS[corners[i]].equals(corner)) {
				// The entity model gives the vertices 0 to 3 the corners (u1, v0), (u0, v0), (u0, v1), (u1, v1) of the area.
				return switch (i) {
					case 0 -> new float[] {a[2], a[1]};
					case 1 -> new float[] {a[0], a[1]};
					case 2 -> new float[] {a[0], a[3]};
					default -> new float[] {a[2], a[3]};
				};
			}
		}
		throw new IllegalStateException(face + " " + corner);
	}

	/**
	 * For a turned limb. This is the face of the upright limb that a face of the turned limb comes from. The limb hangs
	 * down in the entity model and lies forward in the item model, so its lower end (y) is its front end (-z).
	 */
	private static final Map<String, String> TURNED_FACES = Map.of(
		"down", "north", "up", "south", "north", "up", "south", "down", "west", "west", "east", "east");

	private static char flip(final char extent) {
		return extent == 'n' ? 'x' : 'n';
	}

	/**
	 * The faces of a turned limb. The box has the size of the upright limb, width x height x depth in the texture. In the
	 * item model the limb is width x depth x height, along z. A corner of the turned limb is the corner of the upright
	 * limb with y and z exchanged and the new y flipped. The picture area of a face is that of the upright face. The face
	 * gets the rotation that makes the corners fit.
	 */
	private static JsonObject turnedFaces(final Box box, final int textureWidth, final int textureHeight) {
		Box upright = new Box(box.texU(), box.texV(), 0, 0, 0, box.width(), box.height(), box.depth());
		float scaleU = 16.0F / textureWidth;
		float scaleV = 16.0F / textureHeight;
		JsonObject faces = new JsonObject();
		for (Map.Entry<String, String[]> entry : ITEM_FACES.entrySet()) {
			String source = TURNED_FACES.get(entry.getKey());
			String[] corners = entry.getValue();
			float[][] uv = new float[4][];
			for (int i = 0; i < 4; i++) {
				String c = corners[i];
				uv[i] = entityUv(source, "" + c.charAt(0) + flip(c.charAt(2)) + c.charAt(1), upright);
			}
			JsonObject face = null;
			for (int quadrant = 0; quadrant < 4 && face == null; quadrant++) {
				// The vertex i takes the corner (i + quadrant) % 4 of the area. Corner 0 is (minU, minV), 1 is (minU, maxV), 2 is
				// (maxU, maxV) and 3 is (maxU, minV).
				float[] first = uv[(4 - quadrant) % 4];
				float[] third = uv[(6 - quadrant) % 4];
				float[] second = uv[(5 - quadrant) % 4];
				float[] fourth = uv[(7 - quadrant) % 4];
				if (second[0] == first[0] && second[1] == third[1] && fourth[0] == third[0] && fourth[1] == first[1]) {
					face = obj("uv", array(first[0] * scaleU, first[1] * scaleV, third[0] * scaleU, third[1] * scaleV),
						"texture", "#0");
					if (quadrant != 0) {
						face.addProperty("rotation", quadrant * 90);
					}
				}
			}
			if (face == null) {
				throw new IllegalStateException("The turned face " + entry.getKey() + " fits no rotation.");
			}
			faces.add(entry.getKey(), face);
		}
		return faces;
	}

	/** The faces of one box, as the item model needs them. The texture size is in pixels. */
	static JsonObject faces(final Box box, final int textureWidth, final int textureHeight) {
		if (box.turned()) {
			return turnedFaces(box, textureWidth, textureHeight);
		}
		JsonObject faces = new JsonObject();
		for (Map.Entry<String, String[]> entry : ITEM_FACES.entrySet()) {
			String face = entry.getKey();
			String[] corners = entry.getValue();
			float[] v0 = entityUv(face, corners[0], box);
			float[] v1 = entityUv(face, corners[1], box);
			float[] v2 = entityUv(face, corners[2], box);
			float[] v3 = entityUv(face, corners[3], box);
			// An item model face has the corners (minU, minV), (minU, maxV), (maxU, maxV) and (maxU, minV).
			if (v0[0] != v1[0] || v2[0] != v3[0] || v0[1] != v3[1] || v1[1] != v2[1]) {
				throw new IllegalStateException("The face " + face + " needs a rotation.");
			}
			float scaleU = 16.0F / textureWidth;
			float scaleV = 16.0F / textureHeight;
			faces.add(face, obj("uv", array(v0[0] * scaleU, v0[1] * scaleV, v2[0] * scaleU, v2[1] * scaleV),
				"texture", "#0"));
		}
		return faces;
	}

	/**
	 * The item model of some boxes of an entity model. An entity model draws both sides of a face, but an item model draws
	 * the outer side only. A box with the backface "all" also gets the inner side of its faces. A clear part of the
	 * texture then shows the inside of the box. A box with no depth and the backface "north" or "south" has the picture on
	 * that face only. The other face gets a mirrored copy of it.
	 */
	public static JsonObject model(final String texture, final int textureWidth, final int textureHeight, final Box... boxes) {
		JsonArray elements = new JsonArray();
		for (Box box : boxes) {
			float g = box.grow();
			float[] from = {box.x() - g + 8.0F, box.y() - g + 8.0F, box.z() - g + 8.0F};
			float[] to = {box.x() + box.width() + g + 8.0F, box.y() + box.sizeY() + g + 8.0F,
				box.z() + box.sizeZ() + g + 8.0F};
			JsonObject faces = faces(box, textureWidth, textureHeight);
			boolean flat = !box.turned() && box.depth() == 0;
			if (flat && (box.backface().equals("north") || box.backface().equals("south"))) {
				String back = box.backface().equals("north") ? "south" : "north";
				faces.add(back, mirrored(faces.getAsJsonObject(box.backface()), false));
			}
			elements.add(obj("from", array(from[0], from[1], from[2]), "to", array(to[0], to[1], to[2]),
				"faces", faces));
			if (box.backface().equals("all") && !box.turned() && box.depth() > 0) {
				backElements(elements, from, to, faces);
			}
		}
		return obj("textures", obj("0", texture, "particle", texture), "elements", elements);
	}

	/** A face with its picture mirrored on the u axis, or on the v axis if vertical is true. */
	private static JsonObject mirrored(final JsonObject face, final boolean vertical) {
		JsonArray uv = face.getAsJsonArray("uv");
		float u0 = uv.get(0).getAsFloat();
		float v0 = uv.get(1).getAsFloat();
		float u1 = uv.get(2).getAsFloat();
		float v1 = uv.get(3).getAsFloat();
		return obj("uv", vertical ? array(u0, v1, u1, v0) : array(u1, v0, u0, v1), "texture", "#0");
	}

	/**
	 * For each face of a box, a flat element on its plane with the face that looks the other way. The mirror of the
	 * picture keeps each point of the texture at the same place on the plane. The side faces change the u axis between
	 * opposite sides. The top and the bottom face change the v axis.
	 */
	private static void backElements(final JsonArray elements, final float[] from, final float[] to,
		final JsonObject faces) {
		String[][] pairs = {{"west", "east"}, {"east", "west"}, {"down", "up"}, {"up", "down"}, {"north", "south"},
			{"south", "north"}};
		int[] axes = {0, 0, 1, 1, 2, 2};
		for (int i = 0; i < pairs.length; i++) {
			float[] flatFrom = from.clone();
			float[] flatTo = to.clone();
			float plane = i % 2 == 0 ? from[axes[i]] : to[axes[i]];
			flatFrom[axes[i]] = plane;
			flatTo[axes[i]] = plane;
			boolean vertical = axes[i] == 1;
			elements.add(obj("from", array(flatFrom[0], flatFrom[1], flatFrom[2]),
				"to", array(flatTo[0], flatTo[1], flatTo[2]),
				"faces", obj(pairs[i][1], mirrored(faces.getAsJsonObject(pairs[i][0]), vertical))));
		}
	}
}
