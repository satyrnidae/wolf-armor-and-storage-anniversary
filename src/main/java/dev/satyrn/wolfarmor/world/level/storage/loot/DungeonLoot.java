// Adds wolf armor to loot tables and Mangudai books to the pillager outpost chests. A loot table event adds one pool to
// each table. These tables get wolf armor:
// - The dungeon chests.
// - The corridor and crossing chests of the stronghold. The armor has enchantments.
// - The nether fortress chests. The armor has no enchantments, as no other item in that table has.
// - The four common and rare reward tables of the trial chambers. The ominous tables have enchantments.
// - The village armorer chests, with iron and golden armor at enchantment level 15.
// - The village tannery chests, with leather armor.
// - The woodland mansion chests, with diamond armor.
// - The ruined portal chests, with golden armor at enchantment level 15.
// - The end city chests, with diamond armor at enchantment levels 30 to 39.
// - The bastion treasure chests, with golden armor at enchantment levels 30 to 39.
// - The ancient city chests, with diamond armor at enchantment level 20.
// - The abandoned camp common chests, with leather armor, and the secret chests, with leather armor at level 10.
// WolfTiers and MangudaiJson define the pools. This class reads them with the loot pool codec. It replaces the raycast
// of the datapack that searched for the chest after the game filled it.
package dev.satyrn.wolfarmor.world.level.storage.loot;

import com.mojang.serialization.JsonOps;
import dev.satyrn.wolfarmor.WolfArmorMod;
import dev.satyrn.wolfarmor.data.MangudaiJson;
import dev.satyrn.wolfarmor.data.WolfTiers;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;

public final class DungeonLoot {
	private DungeonLoot() {
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			JsonObject json;
			if (key.equals(BuiltInLootTables.SIMPLE_DUNGEON)) {
				json = WolfTiers.dungeonPool();
			} else if (key.equals(BuiltInLootTables.STRONGHOLD_CORRIDOR) || key.equals(BuiltInLootTables.STRONGHOLD_CROSSING)) {
				json = WolfTiers.enchantedPool();
			} else if (key.equals(BuiltInLootTables.NETHER_BRIDGE)) {
				json = WolfTiers.netherBridgePool();
			} else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_COMMON)) {
				json = WolfTiers.vaultCommonPool();
			} else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_COMMON)) {
				json = WolfTiers.vaultOminousCommonPool();
			} else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_RARE)) {
				json = WolfTiers.vaultRarePool();
			} else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_RARE)) {
				json = WolfTiers.vaultOminousRarePool();
			} else if (key.equals(BuiltInLootTables.END_CITY_TREASURE)) {
				json = WolfTiers.endCityPool();
			} else if (key.equals(BuiltInLootTables.BASTION_TREASURE)) {
				json = WolfTiers.bastionTreasurePool();
			} else if (key.equals(BuiltInLootTables.ANCIENT_CITY)) {
				json = WolfTiers.ancientCityPool();
			} else if (key.equals(BuiltInLootTables.ABANDONED_CAMP_COMMON_CHEST)) {
				json = WolfTiers.campCommonPool();
			} else if (key.equals(BuiltInLootTables.ABANDONED_CAMP_SECRET_CHEST)) {
				json = WolfTiers.campSecretPool();
			} else if (key.equals(BuiltInLootTables.WOODLAND_MANSION)) {
				json = WolfTiers.mansionPool();
			} else if (key.equals(BuiltInLootTables.RUINED_PORTAL)) {
				json = WolfTiers.ruinedPortalPool();
			} else if (key.equals(BuiltInLootTables.VILLAGE_TANNERY)) {
				json = WolfTiers.tanneryPool();
			} else if (key.equals(BuiltInLootTables.VILLAGE_ARMORER)) {
				json = WolfTiers.blacksmithPool();
			} else if (key.equals(BuiltInLootTables.PILLAGER_OUTPOST)) {
				json = MangudaiJson.outpostPool();
			} else {
				return;
			}
			LootPool.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json)
				.ifError(error -> WolfArmorMod.LOGGER.warn("Loot pool of {}: {}", key.identifier(), error.message()))
				.result()
				.ifPresent(table::pool);
		});
	}
}
