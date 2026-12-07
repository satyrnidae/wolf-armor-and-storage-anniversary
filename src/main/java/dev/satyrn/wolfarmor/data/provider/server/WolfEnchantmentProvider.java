// Writes the Mangudai enchantment. It is a treasure enchantment that villagers may trade. It is not in
// in_enchanting_table, because it is too strong. The tags of the enchantment are in WolfEnchantmentTagsProvider and
// WolfItemTagsProvider.
package dev.satyrn.wolfarmor.data.provider.server;

import dev.satyrn.wolfarmor.data.MangudaiJson;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class WolfEnchantmentProvider extends JsonProvider {
	public WolfEnchantmentProvider(PackOutput output) {
		super(output, PackOutput.Target.DATA_PACK, "Wolf Armor enchantments");
	}

	@Override
	protected void generate(Sink sink) {
		sink.save("enchantment", "wolfarmor", "mangudai", MangudaiJson.enchantment());
	}
}
