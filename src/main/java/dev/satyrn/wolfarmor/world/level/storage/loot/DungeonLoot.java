// Adds wolf armor to the dungeon chests and Mangudai books to the pillager outpost chests. The corridor and crossing
// chests of the stronghold and the chests of the nether fortress get enchanted wolf armor. A loot table event adds one
// pool to each table. The village weaponsmith chests get iron and golden wolf armor at enchantment level 15.
// WolfTiers.dungeonPool, WolfTiers.enchantedPool, WolfTiers.blacksmithPool and MangudaiJson.outpostPool define the
// pools, and this class reads them
// with the loot pool codec. This replaces the raycast of the datapack that searched for the chest after the game filled
// it.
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
			} else if (key.equals(BuiltInLootTables.STRONGHOLD_CORRIDOR) || key.equals(BuiltInLootTables.STRONGHOLD_CROSSING)
				|| key.equals(BuiltInLootTables.NETHER_BRIDGE)) {
				json = WolfTiers.enchantedPool();
			} else if (key.equals(BuiltInLootTables.VILLAGE_WEAPONSMITH)) {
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
