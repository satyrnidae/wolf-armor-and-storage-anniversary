// An attack costs a tamed wolf hunger. Mob declares the attack, because Wolf does not override it.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin {
	@Inject(method = "doHurtTarget", at = @At("RETURN"))
	private void wolfarmor$attackExhaustion(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && WolfConfig.hunger && (Object) this instanceof Wolf wolf && wolf.isTame()) {
			WolfStorage.of(wolf).hunger.addExhaustion(0.1F);
		}
	}
}
