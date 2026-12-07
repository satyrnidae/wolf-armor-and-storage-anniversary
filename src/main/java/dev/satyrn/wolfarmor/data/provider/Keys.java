// Builds registry keys from ids, for the tag providers. A tag provider adds elements by key.
package dev.satyrn.wolfarmor.data.provider;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public final class Keys {
	private Keys() {
	}

	/** The key of the id in the registry, for example {@code key(Registries.ITEM, "minecraft:chest")}. */
	public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String id) {
		return ResourceKey.create(registry, Identifier.parse(id));
	}
}
