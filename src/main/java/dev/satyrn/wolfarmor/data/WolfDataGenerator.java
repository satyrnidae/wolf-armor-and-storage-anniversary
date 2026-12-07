// Entrypoint of the data generation. Run it with the runDatagen task. The output goes to src/generated/resources.
// The providers are in the package provider.server for the data pack and in provider.client for the resource pack. The
// give functions are text files, so GiveFunctionProvider writes them. Textures and sounds are hand made.
package dev.satyrn.wolfarmor.data;

import dev.satyrn.wolfarmor.data.provider.client.WolfChestModelProvider;
import dev.satyrn.wolfarmor.data.provider.client.WolfEquipmentProvider;
import dev.satyrn.wolfarmor.data.provider.client.WolfMangudaiModelProvider;
import dev.satyrn.wolfarmor.data.provider.client.WolfSlotPlaceholderProvider;
import dev.satyrn.wolfarmor.data.provider.client.WolfSoundDefinitionsProvider;
import dev.satyrn.wolfarmor.data.provider.client.WolfUSEnglishLanguageProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfAdvancementProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEnchantmentProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEnchantmentTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfEntityTypeTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfItemTagsProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfLootTableProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfRecipeProvider;
import dev.satyrn.wolfarmor.data.provider.server.WolfVillagerTradeProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public final class WolfDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();

		// Data pack.
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfRecipeProvider>) WolfRecipeProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfLootTableProvider>) WolfLootTableProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfVillagerTradeProvider>) WolfVillagerTradeProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfEnchantmentProvider>) WolfEnchantmentProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfAdvancementProvider>) WolfAdvancementProvider::new);
		pack.addProvider(WolfItemTagsProvider::new);
		pack.addProvider(WolfEntityTypeTagsProvider::new);
		pack.addProvider(WolfEnchantmentTagsProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<GiveFunctionProvider>) GiveFunctionProvider::new);

		// Resource pack.
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfEquipmentProvider>) WolfEquipmentProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfSlotPlaceholderProvider>) WolfSlotPlaceholderProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfChestModelProvider>) WolfChestModelProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfMangudaiModelProvider>) WolfMangudaiModelProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfSoundDefinitionsProvider>) WolfSoundDefinitionsProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfUSEnglishLanguageProvider>) WolfUSEnglishLanguageProvider::new);
	}
}
