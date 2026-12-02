// Writes the item model of a box that was made for an entity model. An entity model gives each box a texture offset and
// the faces get their pictures by a fixed rule. An item model needs a picture area for each face. This class finds the
// areas, so the box looks the same in both. The model keeps the frame of the entity part: the item model gets the box
// coordinates plus 8, because an item model is drawn around its middle, and the axes are not changed. The placement
// matrix of the display entity does the rest, see WolfPlacement.chestPack.
package dev.satyrn.wolfarmor.datagen;

import static dev.satyrn.wolfarmor.datagen.WolfTiers.array;
import static dev.satyrn.wolfarmor.datagen.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;

final class BoxModel {
	/** A box of an entity model: texture offset, corner and size in model pixels. */
	record Box(int texU, int texV, float x, float y, float z, int width, int height, int depth) {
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

	/** The faces of one box, as the item model needs them. The texture size is in pixels. */
	static JsonObject faces(final Box box, final int textureWidth, final int textureHeight) {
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

	/** The item model of some boxes of an entity model. */
	static JsonObject model(final String texture, final int textureWidth, final int textureHeight, final Box... boxes) {
		JsonArray elements = new JsonArray();
		for (Box box : boxes) {
			elements.add(obj("from", array(box.x() + 8.0F, box.y() + 8.0F, box.z() + 8.0F),
				"to", array(box.x() + box.width() + 8.0F, box.y() + box.height() + 8.0F, box.z() + box.depth() + 8.0F),
				"faces", faces(box, textureWidth, textureHeight)));
		}
		return obj("textures", obj("0", texture, "particle", texture), "elements", elements);
	}
}
