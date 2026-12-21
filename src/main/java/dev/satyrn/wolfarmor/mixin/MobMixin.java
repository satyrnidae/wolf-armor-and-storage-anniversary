// An attack costs a tamed wolf hunger and wears its weapon. Mob declares the attack, because Wolf does not override it.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Targeting;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.Hunger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {

	/** A wolf takes no target that its personality refuses, and none takes a Creeper. Clearing the target is free. */
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$personalityFilter(LivingEntity target, CallbackInfo ci) {
		if (target != null && (Object) this instanceof Wolf wolf && !Targeting.allows(wolf, target)) {
			ci.cancel();
		}
	}

	@Inject(method = "doHurtTarget", at = @At("RETURN"))
	private void wolfarmor$attackExhaustion(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (Object) this instanceof Wolf wolf) {
			Hunger.onAttack(wolf, target);
		}
	}
}
