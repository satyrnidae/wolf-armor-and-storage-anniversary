// A timid wolf runs away from every hostile mob within 8 blocks, except a tiny slime. The run ends on ground that is
// safe, with the ground check of WolfSpearGoal. If the wolf has no way to run, because it has no path or no safe
// ground, it counts as cornered for 2 seconds. A cornered wolf fights back. A leashed or sitting wolf does not run.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfTargeting;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

public final class WolfTimidFleeGoal extends AvoidEntityGoal<Mob> {
	/** The distance in blocks at which the wolf notices a hostile mob. */
	private static final float NOTICE = 8.0F;
	/** The ticks that the wolf counts as cornered after a failed run. */
	private static final int CORNERED_TICKS = 40;

	private final Wolf wolf;

	public WolfTimidFleeGoal(Wolf wolf) {
		super(wolf, Mob.class, mob -> threatens(wolf, mob), NOTICE, 1.2D, 1.5D, mob -> true);
		this.wolf = wolf;
	}

	/**
	 * True if the mob is hostile, not in the ignore tag and not a tiny slime. A tiny slime does no damage. The mob does
	 * not need to target the wolf or its owner.
	 */
	private static boolean threatens(Wolf wolf, LivingEntity entity) {
		return entity instanceof Mob mob && WolfTargeting.isHostile(wolf, mob) && !WolfTargeting.ignores(wolf, mob)
			&& !(mob instanceof Slime slime && slime.getSize() == 1);
	}

	@Override
	public boolean canUse() {
		if (WolfTargeting.personality(this.wolf) != WolfPersonality.TIMID || this.wolf.isInSittingPose()
			|| this.wolf.isLeashed() || this.wolf.isPassenger()) {
			return false;
		}
		boolean found = super.canUse();
		if (found && this.path != null && this.safeEnd()) {
			return true;
		}
		// The wolf is cornered if the path has no safe end, or if no position away from the threat exists. A threat that
		// is already far enough is not a corner.
		if (this.toAvoid != null && (found || DefaultRandomPos.getPosAway(this.wolf, 16, 7, this.toAvoid.position()) == null)) {
			WolfStorage.of(this.wolf).corneredUntil = this.wolf.level().getGameTime() + CORNERED_TICKS;
		}
		return false;
	}

	/** True if the end of the path has safe ground. */
	private boolean safeEnd() {
		return WolfSpearGoal.safe(this.wolf, Vec3.atBottomCenterOf(this.path.getTarget()));
	}

	@Override
	public void start() {
		this.wolf.setTarget(null);
		super.start();
	}
}
