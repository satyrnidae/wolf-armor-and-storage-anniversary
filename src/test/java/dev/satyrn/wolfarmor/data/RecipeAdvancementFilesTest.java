// Checks the paths and rewards of the recipe advancement files. Gson only, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.provider.server.WolfAdvancementProvider;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecipeAdvancementFilesTest {
	@Test
	void providerWritesSixFilesInTheEquipmentFolder() {
		Map<String, JsonObject> files = WolfAdvancementProvider.recipeAdvancements();
		assertEquals(Set.of("recipes/equipment/leather_wolf_armor", "recipes/equipment/copper_wolf_armor",
			"recipes/equipment/iron_wolf_armor", "recipes/equipment/golden_wolf_armor",
			"recipes/equipment/diamond_wolf_armor", "recipes/equipment/netherite_wolf_armor"), files.keySet());
	}

	@Test
	void netheriteFileRewardsTheVanillaRecipe() {
		JsonObject json = WolfAdvancementProvider.recipeAdvancements().get("recipes/equipment/netherite_wolf_armor");
		assertEquals("minecraft:netherite_horse_armor_smithing",
			json.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
	}
}
