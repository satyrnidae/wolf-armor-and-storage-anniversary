// Writes the placeholders of the plain wolf menu. Each one has a model and an item definition. The texture files are
// hand made.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.WolfTiers.array;
import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout;
import net.minecraft.data.PackOutput;

public final class WolfSlotPlaceholderProvider extends JsonProvider {
	/** The folder of the placeholder models and textures, inside models/item and textures/item. */
	private static final String PLACEHOLDER_FOLDER = "gui/container/slot/";
	/** The model and texture id of a placeholder, up to the texture name. */
	private static final String PLACEHOLDER_PATH = "item/" + PLACEHOLDER_FOLDER;

	public WolfSlotPlaceholderProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor slot placeholders");
	}

	@Override
	protected void generate(Sink sink) {
		for (String texture : PlainLayout.TEXTURES) {
			sink.save("models/item", "wolfarmor", PLACEHOLDER_FOLDER + texture, placeholderModel(texture));
			sink.save("items", "wolfarmor", texture + "_slot", placeholderDefinition(texture));
		}
	}

	/**
	 * The model of a placeholder. It is one flat square with the texture. The GUI scales it from 16 to 18 pixels to fill a
	 * slot. The front light keeps the color of the texture.
	 */
	public static JsonObject placeholderModel(String texture) {
		JsonObject face = obj("uv", array(0, 0, 16, 16), "texture", "#0");
		JsonObject element = obj("from", array(0, 0, 8), "to", array(16, 16, 8), "faces", obj("south", face));
		return obj("gui_light", "front", "textures", obj("0", "wolfarmor:" + PLACEHOLDER_PATH + texture),
			"elements", array(element), "display", obj("gui", obj("scale", array(1.125, 1.125, 1))));
	}

	/** The item definition of a placeholder. The model is larger than 16 pixels, so it must draw outside its area. */
	public static JsonObject placeholderDefinition(String texture) {
		return obj("oversized_in_gui", true,
			"model", obj("type", "minecraft:model", "model", "wolfarmor:" + PLACEHOLDER_PATH + texture));
	}
}
