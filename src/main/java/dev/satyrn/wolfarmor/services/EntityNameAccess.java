// The synched data accessors of the entity name. The fields are private in vanilla, so the mod initializer supplies
// them through a mixin accessor. The network code reads them through this interface and has no mixin import.
package dev.satyrn.wolfarmor.services;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;

public interface EntityNameAccess {
	/** The accessor of the custom name. */
	EntityDataAccessor<Optional<Component>> customName();

	/** The accessor of the flag that shows the custom name. */
	EntityDataAccessor<Boolean> customNameVisible();
}
