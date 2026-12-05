// A gallant or aggressive wolf scans for hostile mobs within 16 blocks, once each 20 ticks. It takes the mob of the
// lowest rank, and the nearest mob inside one rank. If the wolf has a target, it switches only to a lower rank.
// The goal sets the target through Mob.setTarget, so the filter of the personality and the Creeper rule apply.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality.Reason;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfTargeting;

import java.util.EnumSet;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfPersonalityScanGoal extends Goal {
	/** The scan range in blocks. */
	static final double RANGE = 16.0D;
	/** The ticks between 2 scans. */
	static final int INTERVAL = 20;

	private final Wolf wolf;
	private Mob found;
	private long nextScan;

	public WolfPersonalityScanGoal(Wolf wolf) {
		this.wolf = wolf;
		this.setFlags(EnumSet.of(Flag.TARGET));
	}

	/**
	 * Chooses the candidate of the lowest rank, and the nearest one inside one rank. If there is a current target, the
	 * choice must have a lower rank than the current target, or the result is null.
	 */
	static <T> T choose(List<T> candidates, ToIntFunction<T> rank, ToDoubleFunction<T> distanceSqr, T current) {
		T best = null;
		for (T candidate : candidates) {
			if (best == null || rank.applyAsInt(candidate) < rank.applyAsInt(best)
				|| rank.applyAsInt(candidate) == rank.applyAsInt(best)
				&& distanceSqr.applyAsDouble(candidate) < distanceSqr.applyAsDouble(best)) {
				best = candidate;
			}
		}
		if (best != null && current != null && rank.applyAsInt(best) >= rank.applyAsInt(current)) {
			return null;
		}
		return best;
	}

	@Override
	public boolean canUse() {
		if (!WolfTargeting.personality(this.wolf).scans() || this.wolf.isInSittingPose() || this.wolf.isPassenger()
			|| this.wolf.getOwner() == null) {
			return false;
		}
		// The selector calls canUse about each 3rd tick, so the goal keeps its own timer.
		long now = this.wolf.level().getGameTime();
		if (now < this.nextScan) {
			return false;
		}
		this.nextScan = now + INTERVAL;
		LivingEntity target = this.wolf.getTarget();
		// A target that is not a mob, for example a player, stays. The scan never replaces it.
		if (target != null && !(target instanceof Mob)) {
			return false;
		}
		Mob current = (Mob) target;
		List<Mob> candidates = this.wolf.level().getEntitiesOfClass(Mob.class,
			this.wolf.getBoundingBox().inflate(RANGE),
			mob -> mob != this.wolf && mob.isAlive() && mob != current && this.wolf.distanceToSqr(mob) <= RANGE * RANGE
				&& this.wolf.canAttack(mob) && WolfTargeting.allows(this.wolf, mob, Reason.PROXIMITY));
		this.found = choose(candidates, mob -> WolfTargeting.rank(this.wolf, mob), this.wolf::distanceToSqr, current);
		return this.found != null;
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		this.wolf.setTarget(this.found);
		this.found = null;
	}
}
