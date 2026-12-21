// Writes the loot table of each wolf armor tier. The give functions and the chest loot of other data packs use them.
package dev.satyrn.wolfarmor.data.provider.server;

import dev.satyrn.wolfarmor.data.ArmorTiers.Tier;
import dev.satyrn.wolfarmor.data.ArmorTiers;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class WolfLootTableProvider extends JsonProvider {
	public WolfLootTableProvider(PackOutput output) {
		super(output, PackOutput.Target.DATA_PACK, "Wolf Armor loot tables");
	}

	@Override
	protected void generate(Sink sink) {
		for (Tier tier : ArmorTiers.TIERS) {
			// For other data packs: {"type":"minecraft:loot_table","value":"wolfarmor:item/iron_wolf_armor"}
			sink.save("loot_table", "wolfarmor", "item/" + tier.item(), ArmorTiers.lootTable(tier));
		}
	}
}
