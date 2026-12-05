// Gives access to the private name data accessors of an entity.
package dev.satyrn.wolfarmor.mixin;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAccessor {
	@Accessor("DATA_CUSTOM_NAME")
	static EntityDataAccessor<Optional<Component>> wolfarmor$customName() {
		throw new AssertionError();
	}

	/** Makes the server send the position and motion of the entity at the next sync. */
	@Accessor("needsSync")
	void wolfarmor$setNeedsSync(boolean needsSync);

	@Accessor("DATA_CUSTOM_NAME_VISIBLE")
	static EntityDataAccessor<Boolean> wolfarmor$customNameVisible() {
		throw new AssertionError();
	}
}
