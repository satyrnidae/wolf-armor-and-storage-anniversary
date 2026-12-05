// Checks the pool of enchanted wolf armor for the stronghold and the nether fortress chests. Gson only.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
	void blacksmithPoolHasUnenchantedIronAndGolden() {
		List<String> tiers = new ArrayList<>();
		for (var entry : WolfTiers.blacksmithPool().getAsJsonArray("entries")) {
			JsonObject e = entry.getAsJsonObject();
			if (e.get("type").getAsString().equals("minecraft:empty")) {
				continue;
			}
			var modifier = e.getAsJsonArray("modifier");
			tiers.add(modifier.get(0).getAsJsonObject().getAsJsonObject("components")
				.getAsJsonObject("minecraft:custom_data").get("tier").getAsString());
			assertEquals(1, modifier.size());
		}
		assertEquals(List.of("iron", "golden"), tiers);
	}

	private static List<String> tiersOf(JsonObject pool) {
		List<String> tiers = new ArrayList<>();
		for (var entry : pool.getAsJsonArray("entries")) {
			JsonObject e = entry.getAsJsonObject();
			if (!e.get("type").getAsString().equals("minecraft:empty")) {
				tiers.add(e.getAsJsonArray("modifier").get(0).getAsJsonObject().getAsJsonObject("components")
					.getAsJsonObject("minecraft:custom_data").get("tier").getAsString());
			}
		}
		return tiers;
	}

	/** The minimum and the maximum of the uniform levels of the first armor entry. */
	private static List<Integer> levelBand(JsonObject pool) {
		for (var entry : pool.getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null && modifier.size() > 1) {
				JsonObject levels = modifier.get(1).getAsJsonObject().getAsJsonObject("levels");
				return List.of(levels.get("min").getAsInt(), levels.get("max").getAsInt());
			}
		}
		return List.of();
	}

	private static boolean enchants(JsonObject pool) {
		for (var entry : pool.getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier == null) {
				continue;
			}
			for (var function : modifier) {
				if (function.getAsJsonObject().get("type").getAsString().equals("minecraft:enchant_with_levels")) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void rareVaultEntriesEnchantInTheBandOfTheVaultGear() {
		var rareEntries = WolfTiers.vaultRareEntries();
		JsonObject rare = WolfTiers.obj("entries", WolfTiers.array(rareEntries.toArray()));
		JsonObject ominous = WolfTiers.obj("entries", WolfTiers.array(WolfTiers.vaultOminousRareEntry()));
		assertEquals(List.of("iron", "diamond"), tiersOf(rare));
		assertEquals(List.of("diamond"), tiersOf(ominous));
		assertEquals(List.of(0, 10), levelBand(WolfTiers.obj("entries", WolfTiers.array(rareEntries.get(0)))));
		assertEquals(List.of(5, 15), levelBand(WolfTiers.obj("entries", WolfTiers.array(rareEntries.get(1)))));
		assertEquals(List.of(10, 20), levelBand(ominous));
		assertEquals(2, rareEntries.get(0).get("weight").getAsInt());
		assertEquals(2, rareEntries.get(1).get("weight").getAsInt());
		assertEquals(3, WolfTiers.vaultOminousRareEntry().get("weight").getAsInt());
	}

	@Test
	void ruinedPortalPoolHasGoldenAtLevel15() {
		assertEquals(List.of("golden"), tiersOf(WolfTiers.ruinedPortalPool()));
		for (var entry : WolfTiers.ruinedPortalPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(15, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void endCityPoolHasEnchantedIronAndDiamond() {
		assertEquals(List.of("iron", "diamond"), tiersOf(WolfTiers.endCityPool()));
		assertTrue(enchants(WolfTiers.endCityPool()));
		var entries = WolfTiers.endCityPool().getAsJsonArray("entries");
		assertEquals(List.of(20, 39), levelBand(WolfTiers.obj("entries", WolfTiers.array(entries.get(1)))));
		assertEquals(List.of(30, 39), levelBand(WolfTiers.obj("entries", WolfTiers.array(entries.get(2)))));
	}

	private static List<String> functionTypes(JsonObject pool) {
		List<String> types = new ArrayList<>();
		for (var entry : pool.getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				for (var function : modifier) {
					types.add(function.getAsJsonObject().get("type").getAsString());
				}
			}
		}
		return types;
	}

	@Test
	void bastionPoolsMatchTheDamageAndEnchantmentsOfTheirTables() {
		assertEquals(List.of("diamond"), tiersOf(WolfTiers.bastionTreasurePool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:set_damage", "minecraft:enchant_randomly"),
			functionTypes(WolfTiers.bastionTreasurePool()));
		assertEquals(List.of("golden"), tiersOf(WolfTiers.bastionBridgePool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:enchant_randomly"),
			functionTypes(WolfTiers.bastionBridgePool()));
		assertEquals(List.of("golden"), tiersOf(WolfTiers.bastionOtherPool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:set_damage"),
			functionTypes(WolfTiers.bastionOtherPool()));
	}

	@Test
	void ancientCityPoolHasDiamondAtLevel20() {
		assertEquals(List.of("diamond"), tiersOf(WolfTiers.ancientCityPool()));
		for (var entry : WolfTiers.ancientCityPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(20, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void campPoolsHoldLeatherWithDyesAndEnchantedCopperInTheSecretChest() {
		assertEquals(List.of("leather"), tiersOf(WolfTiers.campCommonPool()));
		assertEquals(List.of("copper"), tiersOf(WolfTiers.campSecretPool()));
		assertFalse(enchants(WolfTiers.campCommonPool()));
		assertTrue(enchants(WolfTiers.campSecretPool()));
		for (var entry : WolfTiers.campCommonPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertFalse(modifier.get(0).getAsJsonObject().getAsJsonObject("components").has("minecraft:dyed_color"));
				assertEquals("minecraft:set_random_dyes", modifier.get(1).getAsJsonObject().get("type").getAsString());
			}
		}
		for (var entry : WolfTiers.campSecretPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(10, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void mansionPoolHasUnenchantedDiamondOnly() {
		assertEquals(List.of("diamond"), tiersOf(WolfTiers.mansionPool()));
		assertFalse(enchants(WolfTiers.mansionPool()));
	}

	@Test
	void armorerTradesMirrorTheVanillaChestplateTrades() {
		assertEquals(List.of(1, 3, 5), WolfTiers.ARMORER_TIERS.stream().map(WolfTiers::armorerLevel).toList());
		assertEquals(List.of("iron", "chainmail", "diamond"), WolfTiers.ARMORER_TIERS);
		assertEquals(9, WolfTiers.armorerTrade("iron").getAsJsonObject("wants").get("count").getAsInt());
		assertEquals(4, WolfTiers.armorerTrade("chainmail").getAsJsonObject("wants").get("count").getAsInt());
		JsonObject diamond = WolfTiers.armorerTrade("diamond");
		assertEquals(16, diamond.getAsJsonObject("wants").get("count").getAsInt());
		assertEquals(3, diamond.get("max_uses").getAsInt());
		assertEquals("minecraft:enchant_with_levels",
			diamond.getAsJsonArray("given_item_modifier").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(WolfTiers.armorerTrade("iron").has("given_item_modifier"));
		for (String id : WolfTiers.ARMORER_TIERS) {
			assertEquals(1, WolfTiers.armorerTrade(id).getAsJsonObject("gives").get("count").getAsInt());
		}
	}

	@Test
	void netherBridgePoolHasUnenchantedIronGoldenAndDiamond() {
		assertEquals(List.of("iron", "golden", "diamond"), tiersOf(WolfTiers.netherBridgePool()));
		assertFalse(enchants(WolfTiers.netherBridgePool()));
	}

	@Test
	void leatherworkerTradeMirrorsTheVanillaLeatherChestplateTrade() {
		JsonObject trade = WolfTiers.leatherworkerTrade();
		assertEquals(List.of(1, 3), WolfTiers.LEATHERWORKER_LEVELS);
		assertEquals(7, trade.getAsJsonObject("wants").get("count").getAsInt());
		assertEquals(12, trade.get("max_uses").getAsInt());
		assertEquals("minecraft:set_random_dyes",
			trade.getAsJsonArray("given_item_modifier").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(trade.getAsJsonObject("gives").getAsJsonObject("components").has("minecraft:dyed_color"));
		assertEquals("leather",
			trade.getAsJsonObject("gives").getAsJsonObject("components").getAsJsonObject("minecraft:custom_data")
				.get("tier").getAsString());
	}

	@Test
	void tanneryPoolHasUnenchantedLeatherOnly() {
		assertEquals(List.of("leather"), tiersOf(WolfTiers.tanneryPool()));
		assertFalse(enchants(WolfTiers.tanneryPool()));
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
