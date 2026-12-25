// Writes the item models of the quiver for a client without the mod. The boxes come from QuiverParts, so the models
// match QuiverModel of the client. One model has the body, the strap and the arrows. There is one model for each style
// of arrow, each number of arrows, and with or without a rider. Each box turns by its own pose, with the Euler rotation
// of an element. An item model has no scale for a part, so the planes have their final size here. A plane has 2 faces
// that look different ways, and each face has its own picture area, as the model of the client has. The tips of a plane
// are on their own tint layer. A tipped arrow tints them with the potion color. The shafts never take a tint.
package dev.satyrn.wolfarmor.data;

import static dev.satyrn.wolfarmor.data.ArmorTiers.array;
import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.QuiverParts.Part;
import dev.satyrn.wolfarmor.world.entity.QuiverParts.Style;

public final class QuiverJson {
	private static final String QUIVER_TEXTURE = "wolfarmor:entity/wolf/quiver";
	private static final String ARROW = "minecraft:entity/projectiles/arrow";
	private static final String SPECTRAL = "minecraft:entity/projectiles/arrow_spectral";
	private static final String TIPPED = "minecraft:entity/projectiles/arrow_tipped";

	/** The entity textures that the models use. The item atlas needs them as single sources. */
	public static final String[] TEXTURES = {QUIVER_TEXTURE, ARROW, SPECTRAL, TIPPED};

	private QuiverJson() {
	}

	private static String shaftTexture(Style style) {
		return style == Style.SPECTRAL ? SPECTRAL : ARROW;
	}

	private static String tipTexture(Style style) {
		return style == Style.SPECTRAL ? SPECTRAL : style == Style.TIPPED ? TIPPED : ARROW;
	}

	private static JsonObject only(JsonObject faces, String... names) {
		JsonObject kept = new JsonObject();
		for (String name : names) {
			kept.add(name, faces.getAsJsonObject(name).deepCopy());
		}
		return kept;
	}

	private static void texture(JsonObject faces, String texture, boolean tint) {
		for (String face : faces.keySet()) {
			JsonObject f = faces.getAsJsonObject(face);
			f.addProperty("texture", texture);
			if (tint) {
				f.addProperty("tintindex", 0);
			}
		}
	}

	/**
	 * One element. The box is in the frame of its part, in model pixels, and the item model adds 8 for the middle of the
	 * block. The part moves the box by its offset and turns it about the offset by its angles.
	 */
	private static JsonObject element(Part part, float x0, float y0, float z0, float x1, float y1, float z1,
		JsonObject faces) {
		float ox = part.px() + 8.0F;
		float oy = part.py() + 8.0F;
		float oz = part.pz() + 8.0F;
		JsonObject rotation = obj("origin", array(ox, oy, oz));
		rotation.addProperty("x", part.rx());
		rotation.addProperty("y", part.ry());
		rotation.addProperty("z", part.rz());
		return obj("from", array(x0 + ox, y0 + oy, z0 + oz), "to", array(x1 + ox, y1 + oy, z1 + oz),
			"rotation", rotation, "faces", faces);
	}

	/**
	 * The inner side of each face of a box. An entity model draws both sides of a face, but an item model draws the outer
	 * side only. Each face gets a flat element on its plane that looks the other way. The mirror of the picture keeps each
	 * point of the texture at the same place on the plane, so a clear part of the texture shows the inside of the box.
	 */
	private static void inner(JsonArray elements, Part part, float x, float y, float z, float w, float h, float d,
		JsonObject faces) {
		String[][] pairs = {{"west", "east"}, {"east", "west"}, {"down", "up"}, {"up", "down"}, {"north", "south"},
			{"south", "north"}};
		int[] axes = {0, 0, 1, 1, 2, 2};
		float[] from = {x, y, z};
		float[] to = {x + w, y + h, z + d};
		for (int i = 0; i < pairs.length; i++) {
			float[] flatFrom = from.clone();
			float[] flatTo = to.clone();
			float plane = i % 2 == 0 ? from[axes[i]] : to[axes[i]];
			flatFrom[axes[i]] = plane;
			flatTo[axes[i]] = plane;
			JsonObject face = BoxModel.mirrored(faces.getAsJsonObject(pairs[i][0]), axes[i] == 1);
			JsonObject flatFaces = new JsonObject();
			flatFaces.add(pairs[i][1], face);
			elements.add(element(part, flatFrom[0], flatFrom[1], flatFrom[2], flatTo[0], flatTo[1], flatTo[2], flatFaces));
		}
	}

	/** The faces of a box of the size of a part, with a box texture at the column u. */
	private static JsonObject faces(Part part, int u, int textureWidth, int textureHeight) {
		return BoxModel.faces(new BoxModel.Box(u, part.texV(), part.x(), part.y(), part.z(), part.width(), part.height(),
			part.depth()), textureWidth, textureHeight);
	}

	/** The elements of one part. A box has inner faces too. A plane has one element with 2 faces. */
	private static void add(JsonArray elements, Part part) {
		float x0 = part.x() * part.scaleX();
		float y0 = part.y() * part.scaleY();
		float z0 = part.z() * part.scaleZ();
		float x1 = (part.x() + part.width()) * part.scaleX();
		float y1 = (part.y() + part.height()) * part.scaleY();
		float z1 = (part.z() + part.depth()) * part.scaleZ();
		int width = part.kind() == QuiverParts.Kind.BOX ? QuiverParts.TEXTURE_WIDTH : QuiverParts.ARROW_TEXTURE_WIDTH;
		int height = part.kind() == QuiverParts.Kind.BOX ? QuiverParts.TEXTURE_HEIGHT : QuiverParts.ARROW_TEXTURE_HEIGHT;
		JsonObject all = faces(part, part.texU(), width, height);
		switch (part.kind()) {
			case BOX -> {
				texture(all, "#0", false);
				elements.add(element(part, x0, y0, z0, x1, y1, z1, all));
				inner(elements, part, part.x(), part.y(), part.z(), part.width(), part.height(), part.depth(), all);
			}
			case SHAFT, TIP -> {
				JsonObject faces = only(all, "north");
				faces.add("south", faces(part, part.southU(), width, height).getAsJsonObject("south"));
				boolean tip = part.kind() == QuiverParts.Kind.TIP;
				texture(faces, tip ? "#2" : "#1", tip);
				elements.add(element(part, x0, y0, z0, x1, y1, z1, faces));
			}
			case BACK -> {
				// A flat box. Only the 2 faces along x have a picture.
				JsonObject faces = only(all, "east", "west");
				texture(faces, "#1", false);
				elements.add(element(part, x0, y0, z0, x1, y1, z1, faces));
			}
		}
	}

	/** The model of a quiver with some arrows, for a style of arrow. */
	public static JsonObject model(Style style, int count, boolean rider) {
		JsonArray elements = new JsonArray();
		for (Part part : QuiverParts.of(rider)) {
			boolean arrow = !part.group().isEmpty();
			if (!arrow || QuiverParts.ARROWS.indexOf(part.group()) < count) {
				add(elements, part);
			}
		}
		return obj("textures", obj("0", QUIVER_TEXTURE, "1", shaftTexture(style), "2", tipTexture(style),
			"particle", QUIVER_TEXTURE), "elements", elements);
	}

	/** The item definition of a quiver. A tipped arrow tints its tip layer with the potion color of the stack. */
	public static JsonObject definition(Style style, int count, boolean rider) {
		JsonObject inner = obj("type", "minecraft:model", "model", "wolfarmor:item/" + QuiverParts.modelName(style, count, rider));
		if (style == Style.TIPPED && count > 0) {
			inner.add("tints", array(obj("type", "minecraft:potion", "default", 16777215)));
		}
		return obj("model", inner);
	}
}
