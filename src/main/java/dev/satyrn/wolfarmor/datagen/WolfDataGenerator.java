// Entrypoint of the data generation. Run it with the runDatagen task. The output goes to src/generated/resources.
// It writes the data pack JSON, the resource pack JSON and the give functions. Textures and sounds are hand made.
package dev.satyrn.wolfarmor.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public final class WolfDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider((FabricDataGenerator.Pack.Factory<WolfJsonProvider>) WolfJsonProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.Factory<GiveFunctionProvider>) GiveFunctionProvider::new);
	}
}
