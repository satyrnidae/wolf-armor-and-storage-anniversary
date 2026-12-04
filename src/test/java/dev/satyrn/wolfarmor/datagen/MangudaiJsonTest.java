// Checks the JSON of the Mangudai enchantment and the enchanting table cost. Gson only, so no game bootstrap is needed.
package dev.satyrn.wolfarmor.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

class MangudaiJsonTest {
	@Test
	void enchantmentHasTheTagsAndTheLevel() {
		JsonObject json = MangudaiJson.enchantment();
		assertEquals("#wolfarmor:enchantable/mangudai", json.get("supported_items").getAsString());
		assertEquals("#wolfarmor:exclusive_set/mangudai", json.get("exclusive_set").getAsString());
		assertEquals(1, json.get("max_level").getAsInt());
		assertEquals("Mangudai", json.getAsJsonObject("description").get("fallback").getAsString());
		assertTrue(!json.has("effects"));
	}

	@Test
	void topSlotOfAFullTableAlwaysOffersIt() {
		// The lowest modified level of the top slot is still at or above the minimum cost.
		assertTrue(MangudaiJson.modifiedRange(MangudaiJson.topSlot())[0] >= MangudaiJson.MIN_COST);
		assertTrue(MangudaiJson.modifiedRange(MangudaiJson.topSlot())[1] <= MangudaiJson.MAX_COST);
	}

	@Test
	void middleSlotOfAFullTableNeverOffersIt() {
		assertTrue(MangudaiJson.modifiedRange(MangudaiJson.middleSlotMax())[1] < MangudaiJson.MIN_COST);
	}

	@Test
	void tagListsItsValues() {
		assertEquals(2, MangudaiJson.tag("minecraft:loyalty", "minecraft:riptide").getAsJsonArray("values").size());
	}
}
