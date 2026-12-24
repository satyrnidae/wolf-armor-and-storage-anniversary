// Writes the chest of a wolf for a client without the mod. It has one item model for each pack, with the boxes of
// WolfChestModel. The ender chest and each copper weathering have their own models. The models use the entity
// textures directly, through the item atlas.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import dev.satyrn.wolfarmor.data.BoxModel;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import java.util.List;
import net.minecraft.data.PackOutput;

public final class ChestModelProvider extends JsonProvider {
	public ChestModelProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor chest models");
	}

	@Override
	protected void generate(Sink sink) {
		for (ChestVariant chestVariant : ChestVariant.values()) {
			for (CopperWeatheringStage weathering : ChestTextureLookup.stagesOf(chestVariant)) {
				this.pair(sink, ChestTextureLookup.model(chestVariant, weathering),
					"wolfarmor:entity/wolf/" + ChestTextureLookup.texture(chestVariant, weathering));
			}
		}
	}

	private void pair(Sink sink, String model, String texture) {
		sink.save("models/item", "wolfarmor", model + "_right", BoxModel.model(
			texture, 16, 32, new BoxModel.Box(0, 0, 3, -2, 0, 2, 2, 5),
			new BoxModel.Box(0, 7, 3, 0, 0, 3, 4, 5)));
		sink.save("models/item", "wolfarmor", model + "_left", BoxModel.model(
			texture, 16, 32, new BoxModel.Box(0, 16, -5, -2, 0, 2, 2, 5),
			new BoxModel.Box(0, 23, -6, 0, 0, 3, 4, 5)));
		for (String pack : List.of(model + "_right", model + "_left")) {
			sink.save("items", "wolfarmor", pack,
				obj("model", obj("type", "minecraft:model", "model", "wolfarmor:item/" + pack)));
		}
	}
}
