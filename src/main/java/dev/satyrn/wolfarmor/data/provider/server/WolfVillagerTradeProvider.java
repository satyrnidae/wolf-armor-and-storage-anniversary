// Writes the villager trades for wolf armor, and the trade tags of the villager levels. The armorer sells iron,
// chainmail and diamond wolf armor. The leatherworker sells leather wolf armor at the level of the vanilla leather
// horse armor trade.
package dev.satyrn.wolfarmor.data.provider.server;

import dev.satyrn.wolfarmor.data.MangudaiJson;
import dev.satyrn.wolfarmor.data.WolfTiers;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.data.PackOutput;

public final class WolfVillagerTradeProvider extends JsonProvider {
	public WolfVillagerTradeProvider(PackOutput output) {
		super(output, PackOutput.Target.DATA_PACK, "Wolf Armor villager trades");
	}

	@Override
	protected void generate(Sink sink) {
		for (int level : WolfTiers.LEATHERWORKER_LEVELS) {
			String path = "leatherworker/" + level + "/emerald_dyed_leather_wolf_armor";
			sink.save("villager_trade", "wolfarmor", path, WolfTiers.leatherworkerTrade());
			sink.save("tags/villager_trade", "minecraft", "leatherworker/level_" + level,
				MangudaiJson.tag("wolfarmor:" + path));
		}
		for (int level = 1; level <= 5; level += 2) {
			List<String> trades = new ArrayList<>();
			for (String tierId : WolfTiers.ARMORER_TIERS) {
				if (WolfTiers.armorerLevel(tierId) == level) {
					String path = "armorer/" + level + "/emerald_" + tierId + "_wolf_armor";
					sink.save("villager_trade", "wolfarmor", path, WolfTiers.armorerTrade(tierId));
					trades.add("wolfarmor:" + path);
				}
			}
			sink.save("tags/villager_trade", "minecraft", "armorer/level_" + level,
				MangudaiJson.tag(trades.toArray(String[]::new)));
		}
	}
}
