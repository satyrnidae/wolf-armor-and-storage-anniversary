// The per tick hunger work of a tamed wolf. It adds exhaustion from movement and effects, then applies the hunger
// rules.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger;

import dev.satyrn.wolfarmor.mixin.WolfAccessor;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class HungerTick {
	private HungerTick() {
	}

	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		if (!wolf.isTame()) {
			// A wild wolf gets a random food level once, on its first tick. It is full when a player tames it.
			if (!data.hunger.wildRolled()) {
				data.hunger.rollWild(wolf.getRandom());
			}
		} else if (data.hunger.wildRolled()) {
			data.hunger.fillOnTame();
		}
		// The hook runs before the move, so xo and zo equal the position. The tick compares with its own last position.
		double dx = Double.isNaN(data.hungerX) ? 0.0 : wolf.getX() - data.hungerX;
		double dz = Double.isNaN(data.hungerZ) ? 0.0 : wolf.getZ() - data.hungerZ;
		data.hungerX = wolf.getX();
		data.hungerZ = wolf.getZ();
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
		if (wolf.isTame()) {
			whine(wolf);
		}
	}

	/** A hungry wolf whines at random, about once per 10 seconds. A sitting wolf whines too. */
	private static void whine(Wolf wolf) {
		if (wolf.isAlive() && WolfHooks.of(wolf).hunger.level() <= Hunger.WHINE_LEVEL
			&& wolf.getRandom().nextInt(200) == 0) {
			SoundEvent sound = ((WolfAccessor) wolf).wolfarmor$soundSet().whineSound().value();
			wolf.playSound(sound, 0.4F, (wolf.getRandom().nextFloat() - wolf.getRandom().nextFloat()) * 0.2F + 1.0F);
		}
	}
}
