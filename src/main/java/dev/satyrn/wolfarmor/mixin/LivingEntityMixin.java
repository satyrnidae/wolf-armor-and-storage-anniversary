// Drops the inventory of a wolf when it dies. LivingEntity declares the hook, so the injection must target it.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
	private void wolfarmor$dropWolfInventory(ServerLevel level, DamageSource source, boolean killedByPlayer,
		CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			WolfStorage.dropAll(wolf, level);
		}
	}

	/** Damage costs a tamed wolf hunger. The amount depends on the damage source, as it does for a player. */
	@Inject(method = "hurtServer", at = @At("RETURN"))
	private void wolfarmor$hurtExhaustion(ServerLevel level, DamageSource source, float amount,
		CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && WolfConfig.hunger && (Object) this instanceof Wolf wolf && wolf.isTame()) {
			WolfStorage.of(wolf).hunger.addExhaustion(source.getFoodExhaustion());
		}
	}

	@Inject(method = "jumpFromGround", at = @At("TAIL"))
	private void wolfarmor$jumpExhaustion(CallbackInfo ci) {
		if (WolfConfig.hunger && (Object) this instanceof Wolf wolf && wolf.isTame()) {
			WolfStorage.of(wolf).hunger.addExhaustion(wolf.isSprinting() ? 0.2F : 0.05F);
		}
	}
}
