// Entrypoint of the data generation. Run it with the runDatagen task. The output goes to src/generated/resources.
// The providers are in the package provider.server for the data pack and in provider.client for the resource pack. The
// give functions are text files, so GiveFunctionProvider writes them. Textures and sounds are hand made.
package dev.satyrn.wolfarmor.data;

import dev.satyrn.wolfarmor.data.provider.client.ChestModelProvider;
import dev.satyrn.wolfarmor.data.provider.client.EquipmentProvider;
import dev.satyrn.wolfarmor.data.provider.client.MangudaiModelProvider;
import dev.satyrn.wolfarmor.data.provider.client.QuiverModelProvider;
import dev.satyrn.wolfarmor.data.provider.client.SlotPlaceholderProvider;
import dev.satyrn.wolfarmor.data.provider.client.SoundDefinitionsProvider;
import dev.satyrn.wolfarmor.data.provider.client.USEnglishLanguageProvider;
import dev.satyrn.wolfarmor.data.provider.server.VillagerTradeProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfAdvancementProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEnchantmentProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEnchantmentTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEntityTypeTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfItemTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfLootTableProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public final class ModDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();

		// Data pack.
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfRecipeProvider>) WolfRecipeProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfLootTableProvider>) WolfLootTableProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<VillagerTradeProvider>) VillagerTradeProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfEnchantmentProvider>) WolfEnchantmentProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfAdvancementProvider>) WolfAdvancementProvider::new);
		pack.addProvider(WolfItemTagsProvider::new);
		pack.addProvider(WolfEntityTypeTagsProvider::new);
		pack.addProvider(WolfEnchantmentTagsProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<GiveFunctionProvider>) GiveFunctionProvider::new);

		// Resource pack.
		pack.addProvider((FabricDataGenerator.Pack.Factory<EquipmentProvider>) EquipmentProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<SlotPlaceholderProvider>) SlotPlaceholderProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<ChestModelProvider>) ChestModelProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<MangudaiModelProvider>) MangudaiModelProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<QuiverModelProvider>) QuiverModelProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<SoundDefinitionsProvider>) SoundDefinitionsProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<USEnglishLanguageProvider>) USEnglishLanguageProvider::new);
	}
}
