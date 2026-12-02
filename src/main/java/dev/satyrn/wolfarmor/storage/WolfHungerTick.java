// The per tick hunger work of a tamed wolf: exhaustion from movement and effects, then the hunger rules.
package dev.satyrn.wolfarmor.storage;

import dev.satyrn.wolfarmor.mixin.WolfAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfHungerTick {
	private WolfHungerTick() {
	}

	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		double dx = wolf.getX() - wolf.xo;
		double dz = wolf.getZ() - wolf.zo;
		float distance = (float) Math.sqrt(dx * dx + dz * dz);
		if (distance > 0.0F && !wolf.isPassenger()) {
			if (wolf.isInWater()) {
				data.hunger.addExhaustion(0.01F * distance);
			} else if (wolf.onGround() && wolf.isSprinting()) {
				data.hunger.addExhaustion(0.1F * distance);
			}
		}
		MobEffectInstance hungerEffect = wolf.getEffect(MobEffects.HUNGER);
		if (hungerEffect != null) {
			data.hunger.addExhaustion(0.005F * (hungerEffect.getAmplifier() + 1));
		}
		MobEffectInstance saturationEffect = wolf.getEffect(MobEffects.SATURATION);
		if (saturationEffect != null) {
			data.hunger.addStats(saturationEffect.getAmplifier() + 1, 1.0F);
		}
		data.hunger.tick(wolf, level);
		whine(wolf);
	}

	/** A hungry wolf whines at random, about once per 10 seconds. A sitting wolf whines too. */
	private static void whine(Wolf wolf) {
		if (wolf.isAlive() && WolfStorage.of(wolf).hunger.level() <= WolfHunger.WHINE_LEVEL
			&& wolf.getRandom().nextInt(200) == 0) {
			SoundEvent sound = ((WolfAccessor) wolf).wolfarmor$soundSet().whineSound().value();
			wolf.playSound(sound, 0.4F, (wolf.getRandom().nextFloat() - wolf.getRandom().nextFloat()) * 0.2F + 1.0F);
		}
	}
}
