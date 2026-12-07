// Writes the chest of a wolf for a client without the mod. It has one item model for each pack, with the boxes of
// WolfChestModel. The ender chest has its own models. The models use the entity textures directly, through the item
// atlas.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import dev.satyrn.wolfarmor.data.BoxModel;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import java.util.List;
import net.minecraft.data.PackOutput;

public final class WolfChestModelProvider extends JsonProvider {
	public WolfChestModelProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor chest models");
	}

	@Override
	protected void generate(Sink sink) {
		for (String kind : List.of("wolf_chest", "wolf_ender_chest")) {
			String texture = kind.equals("wolf_chest") ? "wolfarmor:entity/wolf/chest" : "wolfarmor:entity/wolf/ender_chest";
			sink.save("models/item", "wolfarmor", kind + "_right", BoxModel.model(
				texture, 16, 32, new BoxModel.Box(0, 0, 3, -2, 0, 2, 2, 5),
				new BoxModel.Box(0, 7, 3, 0, 0, 3, 4, 5)));
			sink.save("models/item", "wolfarmor", kind + "_left", BoxModel.model(
				texture, 16, 32, new BoxModel.Box(0, 16, -5, -2, 0, 2, 2, 5),
				new BoxModel.Box(0, 23, -6, 0, 0, 3, 4, 5)));
			for (String pack : List.of(kind + "_right", kind + "_left")) {
				sink.save("items", "wolfarmor", pack,
					obj("model", obj("type", "minecraft:model", "model", "wolfarmor:item/" + pack)));
			}
		}
	}
}
