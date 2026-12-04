// A wolf that eats in a fight moves while it eats. It faces the target and strafes to the sides, and it steps back if
// the target is near, as a skeleton does. The goal has a higher priority than the fight goals, so they wait until the
// meal ends. A step never goes over an edge or into fire.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;

public final class WolfEatStrafeGoal extends Goal {
	/** The wolf steps back if the target is nearer than this, in blocks. */
	private static final double KEEP_AWAY = 5.0D;
	/** The wolf backs away after a bite until the target is this far, in blocks. */
	private static final double RETREAT_TO = 7.0D;
	private static final int BITE_COOLDOWN = 20;
	private static final float STRAFE_SPEED = 0.5F;
	private static final int STRAFE_MIN = 20;
	private static final int STRAFE_SPREAD = 20;
	/** The wolf looks this far ahead of a step to check the ground, in blocks. */
	private static final double LOOK_AHEAD = 0.8D;

	private final Wolf wolf;
	private final WolfMoveControl control;
	private boolean clockwise;
	private int strafeTicks;
	private int biteCooldown;
	private boolean retreating;

	public WolfEatStrafeGoal(Wolf wolf, WolfMoveControl control) {
		this.wolf = wolf;
		this.control = control;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean active() {
		LivingEntity target = this.wolf.getTarget();
		return target != null && target.isAlive() && WolfStorage.of(this.wolf).eatItem != null
			&& !this.wolf.isInSittingPose() && !this.wolf.isPassenger();
	}

	@Override
	public boolean canUse() {
		return this.active();
	}

	@Override
	public boolean canContinueToUse() {
		return this.active();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.strafeTicks = 0;
		this.retreating = false;
		this.wolf.getNavigation().stop();
	}

	@Override
	public void stop() {
		this.wolf.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = this.wolf.getTarget();
		if (target == null) {
			return;
		}
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
		this.wolf.lookAt(target, 30.0F, 30.0F);
		if (--this.strafeTicks <= 0) {
			this.strafeTicks = STRAFE_MIN + this.wolf.getRandom().nextInt(STRAFE_SPREAD);
			this.clockwise = this.wolf.getRandom().nextBoolean();
		}
		this.biteCooldown = Math.max(this.biteCooldown - 1, 0);
		float distance = this.wolf.distanceTo(target);
		// A target in reach gets a bite. Then the wolf backs away until the target is far enough.
		if (this.biteCooldown <= 0 && this.wolf.isWithinMeleeAttackRange(target)
			&& this.wolf.level() instanceof ServerLevel level) {
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			this.wolf.doHurtTarget(level, target);
			this.biteCooldown = BITE_COOLDOWN;
			this.retreating = true;
		}
		if (this.retreating && distance >= RETREAT_TO) {
			this.retreating = false;
		}
		float forward = this.retreating || distance < KEEP_AWAY ? -STRAFE_SPEED : 0.0F;
		float side = this.clockwise ? STRAFE_SPEED : -STRAFE_SPEED;
		Vec3 look = Vec3.directionFromRotation(0.0F, this.wolf.getYRot());
		Vec3 left = new Vec3(look.z, 0.0D, -look.x);
		Vec3 step = look.scale(forward).add(left.scale(side)).normalize().scale(LOOK_AHEAD);
		if (!WolfSpearGoal.safe(this.wolf, this.wolf.position().add(step))) {
			this.clockwise = !this.clockwise;
			return;
		}
		this.control.strafe(forward, side);
	}
}
