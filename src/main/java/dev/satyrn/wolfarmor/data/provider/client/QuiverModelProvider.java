// Writes the quiver of a wolf for a client without the mod. It has one item model for each style of arrow and each
// number of arrows, and an item definition for each model. The models use the entity textures directly.
package dev.satyrn.wolfarmor.data.provider.client;

import dev.satyrn.wolfarmor.data.QuiverJson;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.QuiverParts.Style;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.data.PackOutput;

public final class QuiverModelProvider extends JsonProvider {
	public QuiverModelProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor quiver models");
	}

	@Override
	protected void generate(Sink sink) {
		Set<String> done = new HashSet<>();
		for (Style style : Style.values()) {
			for (int count = 0; count <= QuiverParts.ARROWS.size(); count++) {
				for (boolean rider : new boolean[] {false, true}) {
					String name = QuiverParts.modelName(style, count, rider);
					// A quiver with no arrows has the same model for each style.
					if (done.add(name)) {
						sink.save("models/item", "wolfarmor", name, QuiverJson.model(style, count, rider));
						sink.save("items", "wolfarmor", name, QuiverJson.definition(style, count, rider));
					}
				}
			}
		}
	}
}
