// Checks that the item atlas has the entity texture of every chest look, so the item models of a vanilla client load.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import org.junit.jupiter.api.Test;

class ChestAtlasTest {
	@Test
	void atlasHasEveryChestTexture() {
		String atlas = MangudaiJson.itemAtlas().toString();
		for (ChestVariant chestVariant : ChestVariant.values()) {
			for (CopperWeatheringStage weathering : ChestTextureLookup.stagesOf(chestVariant)) {
				assertTrue(atlas.contains("wolfarmor:entity/wolf/" + ChestTextureLookup.texture(chestVariant, weathering) + "\""),
					ChestTextureLookup.texture(chestVariant, weathering));
			}
		}
	}
}
