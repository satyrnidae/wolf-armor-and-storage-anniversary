// Checks the pool of enchanted wolf armor for the stronghold and the nether fortress chests. Gson only.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WolfEnchantedPoolTest {
	@Test
	void poolHasIronGoldenAndDiamondAndAnEmptyEntry() {
		List<String> tiers = new ArrayList<>();
		int empty = 0;
		for (var entry : WolfTiers.enchantedPool().getAsJsonArray("entries")) {
			JsonObject e = entry.getAsJsonObject();
			if (e.get("type").getAsString().equals("minecraft:empty")) {
				empty = e.get("weight").getAsInt();
			} else {
				tiers.add(e.getAsJsonArray("modifier").get(0).getAsJsonObject().getAsJsonObject("components")
					.getAsJsonObject("minecraft:custom_data").get("tier").getAsString());
			}
		}
		assertEquals(List.of("iron", "golden", "diamond"), tiers);
		assertTrue(empty > 0);
	}

	@Test
	void blacksmithPoolHasIronAndGoldenAtLevel15() {
		List<String> tiers = new ArrayList<>();
		for (var entry : WolfTiers.blacksmithPool().getAsJsonArray("entries")) {
			JsonObject e = entry.getAsJsonObject();
			if (e.get("type").getAsString().equals("minecraft:empty")) {
				continue;
			}
			var modifier = e.getAsJsonArray("modifier");
			tiers.add(modifier.get(0).getAsJsonObject().getAsJsonObject("components")
				.getAsJsonObject("minecraft:custom_data").get("tier").getAsString());
			assertEquals(15, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
		}
		assertEquals(List.of("iron", "golden"), tiers);
	}

	@Test
	void everyArmorEntryEnchantsAfterItSetsTheComponents() {
		for (var entry : WolfTiers.enchantedPool().getAsJsonArray("entries")) {
			JsonObject e = entry.getAsJsonObject();
			if (e.get("type").getAsString().equals("minecraft:empty")) {
				continue;
			}
			var modifier = e.getAsJsonArray("modifier");
			assertEquals("minecraft:set_components", modifier.get(0).getAsJsonObject().get("type").getAsString());
			var enchant = modifier.get(1).getAsJsonObject();
			assertEquals("minecraft:enchant_with_levels", enchant.get("type").getAsString());
			assertEquals("#minecraft:on_random_loot", enchant.get("options").getAsString());
		}
	}
}
