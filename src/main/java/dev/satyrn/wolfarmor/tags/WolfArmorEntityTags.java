// The entity type tags of the mod, like EntityTypeTags of the game. The datapack of the mod defines them, and a data
// pack may add more entity types to each one. The providers in data.provider.server write the default contents.
package dev.satyrn.wolfarmor.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class WolfArmorEntityTags {
	/** Hostile entity types that an aggressive wolf does not scan for. A command or an attack still makes it fight. */
	public static final TagKey<EntityType<?>> AGGRESSIVE_WOLF_DOES_NOT_INITIATE_ATTACK =
		bind("aggressive_wolf_does_not_initiate_attack");

	/** Hostile entity types that a gallant wolf does not scan for. A command or an attack still makes it fight. */
	public static final TagKey<EntityType<?>> GALLANT_WOLF_DOES_NOT_INITIATE_ATTACK =
		bind("gallant_wolf_does_not_initiate_attack");

	/** Hostile entity types that a timid wolf does not run from. The tag is empty by default. */
	public static final TagKey<EntityType<?>> TIMID_WOLF_DOES_NOT_EVADE = bind("timid_wolf_does_not_evade");

	private WolfArmorEntityTags() {
	}

	private static TagKey<EntityType<?>> bind(String path) {
		return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("wolfarmor", path));
	}
}
