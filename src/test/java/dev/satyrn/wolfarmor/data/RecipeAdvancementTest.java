// Checks the JSON of the recipe advancements. Gson only, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.WolfTiers.Tier;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecipeAdvancementTest {
	private static JsonObject firstItem(JsonObject criterion) {
		return criterion.getAsJsonObject("conditions").getAsJsonArray("items").get(0).getAsJsonObject();
	}

	private static String tierOf(JsonObject criterion) {
		return firstItem(criterion).getAsJsonObject("predicates").getAsJsonObject("minecraft:custom_data").get("tier")
			.getAsString();
	}

	@Test
	void craftedTierHasFourCriteriaInOneGroup() {
		int checked = 0;
		for (Tier tier : WolfTiers.TIERS) {
			if (tier.craft() == null) {
				continue;
			}
			checked++;
			JsonObject json = WolfTiers.recipeAdvancement(tier);
			JsonObject criteria = json.getAsJsonObject("criteria");
			assertEquals(Set.of("has_wolf_armor", "has_helmet", "has_boots", "has_the_recipe"), criteria.keySet());
			JsonArray requirements = json.getAsJsonArray("requirements");
			assertEquals(1, requirements.size());
			assertEquals(4, requirements.get(0).getAsJsonArray().size());
			assertEquals("wolfarmor:" + tier.item(),
				json.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
			assertEquals("wolfarmor:" + tier.item(),
				criteria.getAsJsonObject("has_the_recipe").getAsJsonObject("conditions").getAsJsonArray("recipes").get(0)
					.getAsString());
			assertFalse(json.has("display"));
			assertFalse(json.has("parent"));
		}
		assertEquals(5, checked);
	}

	@Test
	void helmetAndBootsComeFromTheRecipe() {
		JsonObject criteria = WolfTiers.recipeAdvancement(WolfTiers.tier("iron")).getAsJsonObject("criteria");
		assertEquals("minecraft:iron_helmet", firstItem(criteria.getAsJsonObject("has_helmet")).get("items").getAsString());
		assertEquals("minecraft:iron_boots", firstItem(criteria.getAsJsonObject("has_boots")).get("items").getAsString());
	}

	@Test
	void tierWithoutRecipeIsRejected() {
		Tier chainmail = WolfTiers.tier("chainmail");
		assertThrows(IllegalArgumentException.class, () -> WolfTiers.recipeAdvancement(chainmail));
	}

	@Test
	void predicateSeparatesTiersThatShareABaseItem() {
		JsonObject iron = WolfTiers.hasWolfArmor(WolfTiers.tier("iron"));
		JsonObject chain = WolfTiers.hasWolfArmor(WolfTiers.tier("chainmail"));
		assertEquals("minecraft:inventory_changed", iron.get("trigger").getAsString());
		assertEquals("iron", tierOf(iron));
		assertEquals("chainmail", tierOf(chain));
		assertEquals("minecraft:iron_horse_armor", firstItem(iron).get("items").getAsString());
		assertEquals(firstItem(iron).get("items"), firstItem(chain).get("items"));
	}

	@Test
	void smithingAdvancementHasThreeCriteria() {
		JsonObject json = WolfTiers.smithingAdvancement();
		JsonObject criteria = json.getAsJsonObject("criteria");
		assertEquals(Set.of("has_wolf_armor", "has_diamond_wolf_armor", "has_the_recipe"), criteria.keySet());
		assertEquals("netherite", tierOf(criteria.getAsJsonObject("has_wolf_armor")));
		assertEquals("diamond", tierOf(criteria.getAsJsonObject("has_diamond_wolf_armor")));
		assertEquals("minecraft:netherite_horse_armor_smithing",
			criteria.getAsJsonObject("has_the_recipe").getAsJsonObject("conditions").getAsJsonArray("recipes").get(0)
				.getAsString());
		assertEquals(1, json.getAsJsonArray("requirements").size());
		assertEquals(3, json.getAsJsonArray("requirements").get(0).getAsJsonArray().size());
		assertEquals("minecraft:netherite_horse_armor_smithing",
			json.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
		assertFalse(json.has("display"));
	}
}
