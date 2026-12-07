// Writes the entity type tags of the mod. A data pack may add more entity types to each one.
package dev.satyrn.wolfarmor.data.provider.server;

import static dev.satyrn.wolfarmor.data.provider.Keys.key;

import dev.satyrn.wolfarmor.tags.WolfArmorEntityTags;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;

public final class WolfEntityTypeTagsProvider extends FabricTagsProvider.EntityTypeTagsProvider {
	public WolfEntityTypeTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		// An aggressive wolf does not scan for these mobs, because it cannot win. A command, an attack on the owner and an
		// attack on the wolf still make the wolf fight.
		this.tag(WolfArmorEntityTags.AGGRESSIVE_WOLF_DOES_NOT_INITIATE_ATTACK)
			.addAll(types("creeper", "warden", "wither", "ender_dragon", "elder_guardian", "piglin"));
		// A gallant wolf does not scan for these mobs. The Creeper rule of WolfPersonality already refuses a Creeper, so
		// the entry only documents it.
		this.tag(WolfArmorEntityTags.GALLANT_WOLF_DOES_NOT_INITIATE_ATTACK)
			.addAll(types("creeper", "warden", "wither", "ender_dragon", "elder_guardian", "piglin", "iron_golem"));
		// Empty on purpose. A timid wolf does not run from a mob in this tag. A data pack or a modpack fills it.
		this.tag(WolfArmorEntityTags.TIMID_WOLF_DOES_NOT_EVADE);
	}

	private static List<ResourceKey<EntityType<?>>> types(String... ids) {
		return Arrays.stream(ids).map(WolfEntityTypeTagsProvider::type).toList();
	}

	private static ResourceKey<EntityType<?>> type(String id) {
		return key(Registries.ENTITY_TYPE, "minecraft:" + id);
	}
}
