// Writes the item models of the chest for a client without the mod. The boxes come from ChestParts, so the models match
// WolfChestModel of the client. Each pack has its own model, because the rig places the 2 packs separately.
package dev.satyrn.wolfarmor.data;

import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.world.entity.ChestParts;

public final class ChestJson {
	private ChestJson() {
	}

	/** The model of the left or the right pack, with a chest texture. */
	public static JsonObject model(String texture, boolean left) {
		return BoxModel.model(texture, ChestParts.TEXTURE_WIDTH, ChestParts.TEXTURE_HEIGHT,
			ChestParts.side(left).boxes().stream().map(b -> new BoxModel.Box(b.texU(), b.texV(), b.x(), b.y(), b.z(),
				b.width(), b.height(), b.depth(), b.grow())).toArray(BoxModel.Box[]::new));
	}

	/** The item definition of a pack. The name is the name of its item model. */
	public static JsonObject definition(String name) {
		return obj("model", obj("type", "minecraft:model", "model", "wolfarmor:item/" + name));
	}
}
