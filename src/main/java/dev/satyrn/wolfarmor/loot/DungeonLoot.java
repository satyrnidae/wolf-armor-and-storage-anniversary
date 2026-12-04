// Adds wolf armor to the dungeon chests. A loot table event adds one pool to chests/simple_dungeon.
// WolfTiers.dungeonPool defines the pool, and this class reads it with the loot pool codec. This replaces the raycast
// of the datapack that searched for the chest after the game filled it.
package dev.satyrn.wolfarmor.loot;

import com.mojang.serialization.JsonOps;
import dev.satyrn.wolfarmor.WolfArmorMod;
import dev.satyrn.wolfarmor.datagen.WolfTiers;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;

public final class DungeonLoot {
	private DungeonLoot() {
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!key.equals(BuiltInLootTables.SIMPLE_DUNGEON)) {
				return;
			}
			LootPool.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), WolfTiers.dungeonPool())
				.ifError(error -> WolfArmorMod.LOGGER.warn("Dungeon pool: {}", error.message()))
				.result()
				.ifPresent(table::pool);
		});
	}
}
