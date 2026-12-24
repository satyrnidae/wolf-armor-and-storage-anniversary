// Checks the texture and the item model names of each chest variant and copper weathering.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ChestTextureLookupTest {
	@Test
	void plainAndEnderIgnoreTheStage() {
		assertEquals("chest", ChestTextureLookup.texture(ChestVariant.PLAIN, CopperWeatheringStage.OXIDIZED));
		assertEquals("ender_chest", ChestTextureLookup.texture(ChestVariant.ENDER, CopperWeatheringStage.WEATHERED));
		assertEquals("wolf_chest", ChestTextureLookup.model(ChestVariant.PLAIN, CopperWeatheringStage.EXPOSED));
		assertEquals("wolf_ender_chest", ChestTextureLookup.model(ChestVariant.ENDER, CopperWeatheringStage.OXIDIZED));
	}

	@Test
	void copperHasOneTexturePerStage() {
		assertEquals("copper_chest", ChestTextureLookup.texture(ChestVariant.COPPER, CopperWeatheringStage.UNAFFECTED));
		assertEquals("exposed_copper_chest", ChestTextureLookup.texture(ChestVariant.COPPER, CopperWeatheringStage.EXPOSED));
		assertEquals("weathered_copper_chest", ChestTextureLookup.texture(ChestVariant.COPPER, CopperWeatheringStage.WEATHERED));
		assertEquals("oxidized_copper_chest", ChestTextureLookup.texture(ChestVariant.COPPER, CopperWeatheringStage.OXIDIZED));
	}

	@Test
	void copperHasOneModelPerStage() {
		assertEquals("wolf_copper_chest", ChestTextureLookup.model(ChestVariant.COPPER, CopperWeatheringStage.UNAFFECTED));
		assertEquals("wolf_exposed_copper_chest", ChestTextureLookup.model(ChestVariant.COPPER, CopperWeatheringStage.EXPOSED));
		assertEquals("wolf_weathered_copper_chest", ChestTextureLookup.model(ChestVariant.COPPER, CopperWeatheringStage.WEATHERED));
		assertEquals("wolf_oxidized_copper_chest", ChestTextureLookup.model(ChestVariant.COPPER, CopperWeatheringStage.OXIDIZED));
	}

	@Test
	void everyTextureAndModelPairHasAFile() {
		for (ChestVariant chestVariant : ChestVariant.values()) {
			for (CopperWeatheringStage weathering : ChestTextureLookup.stagesOf(chestVariant)) {
				Path texture = Path.of("src/main/resources/assets/wolfarmor/textures/entity/wolf/"
					+ ChestTextureLookup.texture(chestVariant, weathering) + ".png");
				assertTrue(Files.exists(texture), texture.toString());
				for (String side : new String[] {"_left", "_right"}) {
					String name = ChestTextureLookup.model(chestVariant, weathering) + side;
					assertTrue(Files.exists(Path.of("src/generated/resources/assets/wolfarmor/models/item/" + name
						+ ".json")), name);
					assertTrue(Files.exists(Path.of("src/generated/resources/assets/wolfarmor/items/" + name
						+ ".json")), name);
				}
			}
		}
	}
}
