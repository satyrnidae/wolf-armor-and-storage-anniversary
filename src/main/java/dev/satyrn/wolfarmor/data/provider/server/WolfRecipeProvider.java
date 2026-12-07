// Writes the crafting recipes of the wolf armor tiers and the netherite smithing recipe of the horse armor.
package dev.satyrn.wolfarmor.data.provider.server;

import dev.satyrn.wolfarmor.data.WolfTiers;
import dev.satyrn.wolfarmor.data.WolfTiers.Tier;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class WolfRecipeProvider extends JsonProvider {
	public WolfRecipeProvider(PackOutput output) {
		super(output, PackOutput.Target.DATA_PACK, "Wolf Armor recipes");
	}

	@Override
	protected void generate(Sink sink) {
		for (Tier tier : WolfTiers.TIERS) {
			if (tier.craft() != null) {
				sink.save("recipe", "wolfarmor", tier.item(), WolfTiers.recipe(tier));
			}
		}
		sink.save("recipe", "minecraft", "netherite_horse_armor_smithing", WolfTiers.netheriteSmithing());
	}
}
