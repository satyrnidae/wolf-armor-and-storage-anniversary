// Writes the chest of a wolf for a client without the mod. It has one item model for each pack and an item definition for
// each model. The ender chest and each copper weathering have their own models. The models use the entity textures
// directly, through the item atlas.
package dev.satyrn.wolfarmor.data.provider.client;

import dev.satyrn.wolfarmor.data.ChestJson;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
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
		for (boolean left : new boolean[] {false, true}) {
			String name = model + (left ? "_left" : "_right");
			sink.save("models/item", "wolfarmor", name, ChestJson.model(texture, left));
			sink.save("items", "wolfarmor", name, ChestJson.definition(name));
		}
	}
}
