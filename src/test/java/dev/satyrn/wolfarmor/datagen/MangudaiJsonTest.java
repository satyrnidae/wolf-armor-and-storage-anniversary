// Checks the JSON of the Mangudai enchantment and its tags. Gson only, so the test needs no game bootstrap.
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
	void tagListsItsValues() {
		assertEquals(2, MangudaiJson.tag("minecraft:loyalty", "minecraft:riptide").getAsJsonArray("values").size());
	}
}
