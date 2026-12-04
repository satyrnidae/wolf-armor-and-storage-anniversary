// A timid wolf runs away from a hostile mob that targets the wolf or its owner. The run ends on ground that is safe, with
// the ground check of WolfSpearGoal. If the wolf has no way to run, because it has no path or no safe ground, it counts
// as cornered for 2 seconds. A cornered wolf fights back. A leashed or sitting wolf does not run.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfTargeting;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;

public final class WolfTimidFleeGoal extends AvoidEntityGoal<Mob> {
	/** The distance in blocks at which the wolf notices a threat. */
	private static final float NOTICE = 12.0F;
	/** The ticks that the wolf counts as cornered after a failed run. */
	private static final int CORNERED_TICKS = 40;

	private final Wolf wolf;

	public WolfTimidFleeGoal(Wolf wolf) {
		super(wolf, Mob.class, mob -> threatens(wolf, mob), NOTICE, 1.2D, 1.5D, mob -> true);
		this.wolf = wolf;
	}

	/** True if the mob is hostile to the wolf and targets the wolf or its owner. */
	private static boolean threatens(Wolf wolf, LivingEntity entity) {
		if (!(entity instanceof Mob mob) || mob.getTarget() == null) {
			return false;
		}
		LivingEntity victim = mob.getTarget();
		return (victim == wolf || victim == wolf.getOwner()) && WolfTargeting.isHostile(wolf, mob);
	}

	@Override
	public boolean canUse() {
		if (WolfTargeting.personality(this.wolf) != WolfPersonality.TIMID || this.wolf.isInSittingPose()
			|| this.wolf.isLeashed() || this.wolf.isPassenger()) {
			return false;
		}
		if (super.canUse() && this.path != null && this.safeEnd()) {
			return true;
		}
		if (this.toAvoid != null) {
			// A threat is near and the wolf cannot get away from it.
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
