// Writes the equipment asset, the item model and the item definition of each wolf armor tier. One image is one layer.
// The game draws the vanilla glint on the first layer only, so the belt, straps and plates are one image. Leather
// keeps its overlay as a second layer, because the base is dyed and the overlay is not.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.WolfTiers.array;
import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.WolfTiers;
import dev.satyrn.wolfarmor.data.WolfTiers.Tier;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class WolfEquipmentProvider extends JsonProvider {
	public WolfEquipmentProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor equipment assets");
	}

	@Override
	protected void generate(Sink sink) {
		for (Tier tier : WolfTiers.TIERS) {
			JsonObject layer = obj("texture", "wolfarmor:" + tier.id());
			if (tier.dyeable()) {
				layer.add("dyeable", obj("color_when_undyed", WolfTiers.LEATHER_BROWN));
			}
			JsonArray layers = array(layer);
			if (tier.dyeable()) {
				layers.add(obj("texture", "wolfarmor:" + tier.id() + "_overlay"));
			}
			sink.save("equipment", "wolfarmor", tier.id(), obj("layers", obj("wolf_body", layers)));

			JsonObject textures = obj("layer0", "wolfarmor:item/" + tier.item());
			JsonObject entry = obj("type", "minecraft:model", "model", "wolfarmor:item/" + tier.item());
			if (tier.dyeable()) {
				textures.addProperty("layer1", "wolfarmor:item/" + tier.item() + "_overlay");
				entry.add("tints", array(obj("type", "minecraft:dye", "default", WolfTiers.LEATHER_BROWN),
					obj("type", "minecraft:constant", "value", -1)));
			}
			sink.save("models/item", "wolfarmor", tier.item(),
				obj("parent", "minecraft:item/generated", "textures", textures));
			sink.save("items", "wolfarmor", tier.item(), obj("model", entry));
		}
	}
}
