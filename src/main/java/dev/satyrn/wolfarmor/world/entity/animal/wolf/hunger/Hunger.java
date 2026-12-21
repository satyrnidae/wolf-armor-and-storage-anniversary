// Hunger of one wolf. A port of CreatureFoodStats of the 1.12.2 mod. It has food level, saturation and exhaustion.
// Exhaustion lowers saturation and then the food level. A fed wolf heals. A starved wolf loses health.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class Hunger {
	public static final int MAX = 20;
	/** A starving wolf stops at 4 hearts, unless the server option allows starvation. */
	private static final float SAFE_HEALTH = 8.0F;
	/** The wolf heals from saturation only if the food level is at least this value. */
	private static final int HEAL_LEVEL = 18;
	/** Food level at or below which a wolf whines. 6 is 3 drumsticks. */
	public static final int WHINE_LEVEL = 6;

	/** A wild wolf hunts only if its food level is below this value, which is 50% of the maximum. */
	public static final int HUNT_BELOW = MAX / 2;
	/** A wild wolf eats food from the ground if its food level is below this value. */
	public static final int EAT_BELOW = 16;

	private int level = MAX;
	private float saturation = 5.0F;
	private float exhaustion;
	private int timer;
	/** True after the first roll of a wild wolf, until a player tames it. */
	private boolean wildRolled;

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

	public boolean wildRolled() {
		return this.wildRolled;
	}

	/** The first food level of a wild wolf, from 4 to 20, with a small random saturation. */
	public void rollWild(net.minecraft.util.RandomSource random) {
		this.level = 4 + random.nextInt(MAX - 3);
		this.saturation = random.nextInt(Math.min(this.level, 5) + 1);
		this.exhaustion = 0.0F;
		this.wildRolled = true;
	}

	/** A player tamed the wolf. The wolf gets a full food level. */
	public void fillOnTame() {
		this.level = MAX;
		this.saturation = 5.0F;
		this.exhaustion = 0.0F;
		this.wildRolled = false;
	}

	/** True if the wolf is hungry enough to hunt. Without the hunger option, a wolf always hunts. */
	public static boolean wantsPrey(Wolf wolf) {
		return !WolfConfig.hunger || WolfHooks.of(wolf).hunger.level() < HUNT_BELOW;
	}

	public void addStats(int nutrition, float saturationValue) {
		this.level = Math.min(this.level + nutrition, MAX);
		this.saturation = Math.min(this.saturation + saturationValue, (float) this.level);
	}

	public void addExhaustion(float amount) {
		this.exhaustion = Math.min(this.exhaustion + amount, 40.0F);
	}

	/** Adds exhaustion to a tamed wolf if the hunger option is on. A wild wolf does not tire. */
	public static void exhaust(Wolf wolf, float amount) {
		if (WolfConfig.hunger && wolf.isTame()) {
			WolfHooks.of(wolf).hunger.addExhaustion(amount);
		}
	}

	/** The exhaustion of a jump. A sprinting wolf pays more. */
	public static void onJump(Wolf wolf) {
		exhaust(wolf, wolf.isSprinting() ? 0.2F : 0.05F);
	}

	/** The exhaustion of damage. The damage source sets the amount, as it does for a player. */
	public static void onHurt(Wolf wolf, DamageSource source) {
		exhaust(wolf, source.getFoodExhaustion());
	}

	/** The exhaustion of a hit that landed. A mob attack never wears the weapon in vanilla, so the wolf wears it here. */
	public static void onAttack(Wolf wolf, Entity target) {
		if (!wolf.isTame()) {
			return;
		}
		exhaust(wolf, 0.1F);
		if (target instanceof LivingEntity living) {
			wolf.getMainHandItem().postHurtEnemy(living, wolf);
		}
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
		} else if (this.level <= 0 && wolf.isTame()) {
			// A wild wolf never starves.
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
		output.putBoolean("wild_rolled", this.wildRolled);
	}

	public void load(ValueInput input) {
		this.level = input.getIntOr("level", MAX);
		this.saturation = input.getFloatOr("saturation", 5.0F);
		this.exhaustion = input.getFloatOr("exhaustion", 0.0F);
		this.timer = input.getIntOr("timer", 0);
		this.wildRolled = input.getBooleanOr("wild_rolled", false);
	}
}
