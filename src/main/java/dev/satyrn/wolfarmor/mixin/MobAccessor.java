// Gives plain code and the wolf mixin access to the protected goal selector of a mob.
package dev.satyrn.wolfarmor.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("goalSelector")
	GoalSelector wolfarmor$goalSelector();

	@Accessor("targetSelector")
	GoalSelector wolfarmor$targetSelector();

	@SuppressWarnings("rawtypes")
	@Accessor("moveControl")
	void wolfarmor$setMoveControl(MoveControl control);
}
