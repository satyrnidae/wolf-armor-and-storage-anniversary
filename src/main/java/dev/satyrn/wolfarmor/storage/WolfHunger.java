// Hunger of one wolf. A port of CreatureFoodStats of the 1.12.2 mod: food level, saturation and exhaustion.
// Exhaustion lowers saturation and then the food level. A fed wolf heals. A starved wolf loses health.
package dev.satyrn.wolfarmor.storage;

import dev.satyrn.wolfarmor.config.WolfConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class WolfHunger {
	public static final int MAX = 20;
	/** A starving wolf stops at 4 hearts, unless the server option allows starvation. */
	private static final float SAFE_HEALTH = 8.0F;
	/** The wolf heals from saturation only if the food level is at least this value. */
	private static final int HEAL_LEVEL = 18;
	/** Food level at or below which a wolf whines. 6 is 3 drumsticks. */
	public static final int WHINE_LEVEL = 6;

	private int level = MAX;
	private float saturation = 5.0F;
	private float exhaustion;
	private int timer;

	public int level() {
		return this.level;
	}

	public float saturation() {
		return this.saturation;
	}

	public boolean needFood() {
		return this.level < MAX;
	}

	/** The food level in drumsticks, rounded up. A wolf with 1 food point shows 1 drumstick. */
	public int drumsticks() {
		return (this.level + 1) / 2;
	}

	public void addStats(int nutrition, float saturationValue) {
		this.level = Math.min(this.level + nutrition, MAX);
		this.saturation = Math.min(this.saturation + saturationValue, (float) this.level);
	}

	public void addExhaustion(float amount) {
		this.exhaustion = Math.min(this.exhaustion + amount, 40.0F);
	}

	/** Runs once per tick on a server for a tamed wolf. */
	public void tick(Wolf wolf, ServerLevel serverLevel) {
		if (this.exhaustion > 4.0F) {
			this.exhaustion -= 4.0F;
			if (this.saturation > 0.0F) {
				this.saturation = Math.max(this.saturation - 1.0F, 0.0F);
			} else {
				this.level = Math.max(this.level - 1, 0);
			}
		}
		boolean regeneration = serverLevel.getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
		boolean hurt = wolf.getHealth() > 0.0F && wolf.getHealth() < wolf.getMaxHealth();
		// Healing follows the rules of a player.
		if (regeneration && hurt && this.saturation > 0.0F && this.level >= MAX) {
			// Fast heal: a full food level and saturation heal every 10 ticks and spend the saturation.
			if (++this.timer >= 10) {
				float spent = Math.min(this.saturation, 6.0F);
				wolf.heal(spent / 6.0F);
				this.addExhaustion(spent);
				this.timer = 0;
			}
		} else if (regeneration && hurt && this.level >= HEAL_LEVEL) {
			// Slow heal: a food level of 18 or more heals 1 health every 80 ticks.
			if (++this.timer >= 80) {
				wolf.heal(1.0F);
				this.addExhaustion(6.0F);
				this.timer = 0;
			}
		} else if (this.level <= 0) {
			if (++this.timer > 80) {
				float floor = WolfConfig.starvation ? 0.0F : SAFE_HEALTH;
				if (wolf.getHealth() > floor) {
					wolf.hurtServer(serverLevel, serverLevel.damageSources().starve(), 1.0F);
				}
				this.timer = 0;
			}
		} else {
			this.timer = 0;
		}
	}

	public void save(ValueOutput output) {
		output.putInt("level", this.level);
		output.putFloat("saturation", this.saturation);
		output.putFloat("exhaustion", this.exhaustion);
		output.putInt("timer", this.timer);
	}

	public void load(ValueInput input) {
		this.level = input.getIntOr("level", MAX);
		this.saturation = input.getFloatOr("saturation", 5.0F);
		this.exhaustion = input.getFloatOr("exhaustion", 0.0F);
		this.timer = input.getIntOr("timer", 0);
	}
}
