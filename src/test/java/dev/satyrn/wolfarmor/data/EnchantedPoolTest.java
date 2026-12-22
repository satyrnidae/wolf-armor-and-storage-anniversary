// Checks the pool of enchanted wolf armor for the stronghold and the nether fortress chests. Gson only.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnchantedPoolTest {
	@Test
	void poolHasIronGoldenAndDiamondAndAnEmptyEntry() {
		List<String> tiers = new ArrayList<>();
		int empty = 0;
		for (var entry : ArmorTiers.enchantedPool().getAsJsonArray("entries")) {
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
		for (var entry : ArmorTiers.blacksmithPool().getAsJsonArray("entries")) {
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
		var rareEntries = ArmorTiers.vaultRareEntries();
		JsonObject rare = ArmorTiers.obj("entries", ArmorTiers.array(rareEntries.toArray()));
		JsonObject ominous = ArmorTiers.obj("entries", ArmorTiers.array(ArmorTiers.vaultOminousRareEntry()));
		assertEquals(List.of("iron", "diamond"), tiersOf(rare));
		assertEquals(List.of("diamond"), tiersOf(ominous));
		assertEquals(List.of(0, 10), levelBand(ArmorTiers.obj("entries", ArmorTiers.array(rareEntries.get(0)))));
		assertEquals(List.of(5, 15), levelBand(ArmorTiers.obj("entries", ArmorTiers.array(rareEntries.get(1)))));
		assertEquals(List.of(10, 20), levelBand(ominous));
		assertEquals(2, rareEntries.get(0).get("weight").getAsInt());
		assertEquals(2, rareEntries.get(1).get("weight").getAsInt());
		assertEquals(3, ArmorTiers.vaultOminousRareEntry().get("weight").getAsInt());
	}

	@Test
	void ruinedPortalPoolHasGoldenAtLevel15() {
		assertEquals(List.of("golden"), tiersOf(ArmorTiers.ruinedPortalPool()));
		for (var entry : ArmorTiers.ruinedPortalPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(15, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void endCityPoolHasEnchantedIronAndDiamond() {
		assertEquals(List.of("iron", "diamond"), tiersOf(ArmorTiers.endCityPool()));
		assertTrue(enchants(ArmorTiers.endCityPool()));
		var entries = ArmorTiers.endCityPool().getAsJsonArray("entries");
		assertEquals(List.of(20, 39), levelBand(ArmorTiers.obj("entries", ArmorTiers.array(entries.get(1)))));
		assertEquals(List.of(30, 39), levelBand(ArmorTiers.obj("entries", ArmorTiers.array(entries.get(2)))));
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
		assertEquals(List.of("diamond"), tiersOf(ArmorTiers.bastionTreasurePool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:set_damage", "minecraft:enchant_randomly"),
			functionTypes(ArmorTiers.bastionTreasurePool()));
		assertEquals(List.of("golden"), tiersOf(ArmorTiers.bastionBridgePool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:enchant_randomly"),
			functionTypes(ArmorTiers.bastionBridgePool()));
		assertEquals(List.of("golden"), tiersOf(ArmorTiers.bastionOtherPool()));
		assertEquals(List.of("minecraft:set_components", "minecraft:set_damage"),
			functionTypes(ArmorTiers.bastionOtherPool()));
	}

	@Test
	void ancientCityPoolHasDiamondAtLevel20() {
		assertEquals(List.of("diamond"), tiersOf(ArmorTiers.ancientCityPool()));
		for (var entry : ArmorTiers.ancientCityPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(20, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void campPoolsHoldLeatherWithDyesAndEnchantedCopperInTheSecretChest() {
		assertEquals(List.of("leather"), tiersOf(ArmorTiers.campCommonPool()));
		assertEquals(List.of("copper"), tiersOf(ArmorTiers.campSecretPool()));
		assertFalse(enchants(ArmorTiers.campCommonPool()));
		assertTrue(enchants(ArmorTiers.campSecretPool()));
		for (var entry : ArmorTiers.campCommonPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertFalse(modifier.get(0).getAsJsonObject().getAsJsonObject("components").has("minecraft:dyed_color"));
				assertEquals("minecraft:set_random_dyes", modifier.get(1).getAsJsonObject().get("type").getAsString());
			}
		}
		for (var entry : ArmorTiers.campSecretPool().getAsJsonArray("entries")) {
			var modifier = entry.getAsJsonObject().getAsJsonArray("modifier");
			if (modifier != null) {
				assertEquals(10, modifier.get(1).getAsJsonObject().get("levels").getAsInt());
			}
		}
	}

	@Test
	void mansionPoolHasUnenchantedDiamondOnly() {
		assertEquals(List.of("diamond"), tiersOf(ArmorTiers.mansionPool()));
		assertFalse(enchants(ArmorTiers.mansionPool()));
	}

	@Test
	void armorerTradesMirrorTheVanillaChestplateTrades() {
		assertEquals(List.of(1, 3, 5), ArmorTiers.ARMORER_TIERS.stream().map(ArmorTiers::armorerLevel).toList());
		assertEquals(List.of("iron", "chainmail", "diamond"), ArmorTiers.ARMORER_TIERS);
		assertEquals(9, ArmorTiers.armorerTrade("iron").getAsJsonObject("wants").get("count").getAsInt());
		assertEquals(4, ArmorTiers.armorerTrade("chainmail").getAsJsonObject("wants").get("count").getAsInt());
		JsonObject diamond = ArmorTiers.armorerTrade("diamond");
		assertEquals(16, diamond.getAsJsonObject("wants").get("count").getAsInt());
		assertEquals(3, diamond.get("max_uses").getAsInt());
		assertEquals("minecraft:enchant_with_levels",
			diamond.getAsJsonArray("given_item_modifier").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(ArmorTiers.armorerTrade("iron").has("given_item_modifier"));
		for (String id : ArmorTiers.ARMORER_TIERS) {
			assertEquals(1, ArmorTiers.armorerTrade(id).getAsJsonObject("gives").get("count").getAsInt());
		}
	}

	@Test
	void netherBridgePoolHasUnenchantedIronGoldenAndDiamond() {
		assertEquals(List.of("iron", "golden", "diamond"), tiersOf(ArmorTiers.netherBridgePool()));
		assertFalse(enchants(ArmorTiers.netherBridgePool()));
	}

	@Test
	void leatherworkerTradeMirrorsTheVanillaLeatherHorseArmorTrade() {
		JsonObject trade = ArmorTiers.leatherworkerTrade();
		assertEquals(List.of(4), ArmorTiers.LEATHERWORKER_LEVELS);
		assertEquals(6, trade.getAsJsonObject("wants").get("count").getAsInt());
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
		assertEquals(List.of("leather"), tiersOf(ArmorTiers.tanneryPool()));
		assertFalse(enchants(ArmorTiers.tanneryPool()));
	}

	@Test
	void everyArmorEntryEnchantsAfterItSetsTheComponents() {
		for (var entry : ArmorTiers.enchantedPool().getAsJsonArray("entries")) {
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
