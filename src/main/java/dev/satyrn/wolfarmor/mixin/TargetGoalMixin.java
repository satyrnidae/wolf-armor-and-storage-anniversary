// Ends a target goal of a wolf when the personality filter in MobMixin refused its target. The goal keeps its own copy
// of the target, so without this it would keep the TARGET flag and block the scan goal.
package dev.satyrn.wolfarmor.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetGoal.class)
public abstract class TargetGoalMixin {
	@Shadow
	@Final
	protected Mob mob;

	@Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$endRefusedTarget(CallbackInfoReturnable<Boolean> cir) {
		// The goal sets the target at its start. If a wolf has none now, the filter refused it.
		if (this.mob instanceof Wolf && this.mob.getTarget() == null) {
			cir.setReturnValue(false);
		}
	}
}
