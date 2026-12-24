// Adds the pickup from a sitting wolf to the idle activity of a Copper Golem. The logic is in PickUpFromWolf.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.world.entity.ai.behavior.PickUpFromWolf;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CopperGolemAi.class)
public abstract class CopperGolemAiMixin {
	@Inject(method = "initIdleActivity", at = @At("RETURN"), cancellable = true)
	private static void wolfarmor$pickUpFromWolf(CallbackInfoReturnable<ActivityData<CopperGolem>> cir) {
		cir.setReturnValue(PickUpFromWolf.addTo(cir.getReturnValue()));
	}
}
