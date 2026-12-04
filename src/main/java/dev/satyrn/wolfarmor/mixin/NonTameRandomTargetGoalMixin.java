// A wild wolf hunts its prey only if it is hungry. The vanilla goal picks sheep, rabbits, foxes and baby turtles.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHunger;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NonTameRandomTargetGoal.class)
public abstract class NonTameRandomTargetGoalMixin {
	@Shadow
	@Final
	private TamableAnimal tamableMob;

	@Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$onlyHungry(CallbackInfoReturnable<Boolean> cir) {
		if (this.tamableMob instanceof Wolf wolf && !WolfHunger.wantsPrey(wolf)) {
			cir.setReturnValue(false);
		}
	}
}
