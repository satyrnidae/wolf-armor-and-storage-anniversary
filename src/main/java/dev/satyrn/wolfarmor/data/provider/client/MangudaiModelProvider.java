// Writes the Mangudai rider for a client without the mod. It has a model with the boxes of RiderBoxes, and the pull
// stages of the weapon that it holds. The models use the entity textures directly. The item atlas needs the entity
// textures of the riders and of the chests as single sources.
package dev.satyrn.wolfarmor.data.provider.client;

import dev.satyrn.wolfarmor.data.MangudaiJson;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import dev.satyrn.wolfarmor.world.entity.RiderBoxes;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import net.minecraft.data.PackOutput;

public final class MangudaiModelProvider extends JsonProvider {
	public MangudaiModelProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor Mangudai models");
	}

	@Override
	protected void generate(Sink sink) {
		for (MangudaiKind kind : MangudaiJson.RIDERS) {
			String name = RiderBoxes.modelName(kind);
			sink.save("models/item", "wolfarmor", name, MangudaiJson.riderModel(kind, false));
			if (!RiderBoxes.outerParts(kind).isEmpty()) {
				sink.save("models/item", "wolfarmor", name + "_outer", MangudaiJson.riderModel(kind, true));
			}
			sink.save("items", "wolfarmor", name, MangudaiJson.riderDefinition(kind));
		}
		sink.save("atlases", "minecraft", "items", MangudaiJson.itemAtlas());
		MangudaiJson.PULL_MODELS.forEach((name, model) ->
			sink.save("items", "wolfarmor", name, MangudaiJson.definition(model)));
	}
}
