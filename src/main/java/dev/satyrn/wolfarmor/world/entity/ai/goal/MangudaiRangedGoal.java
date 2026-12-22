// The fight of a wolf with a bow, crossbow or trident rider. It fights like a skeleton. It keeps its distance from the
// target, strafes to the sides and walks back if the target comes close. It goes to the target if the target is far. The
// rider does the shooting.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiTiming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;

public final class MangudaiRangedGoal extends MangudaiGoal {
	/** The wolf walks back if the target is closer than this part of the range. */
	private static final double BACK_AT = 0.25D;
	/** The wolf walks forward if the target is farther than this part of the range. */
	private static final double FORWARD_AT = 0.75D;
	/** The wolf keeps a strafe direction for 20 to 40 ticks, as a skeleton does. */
	private static final int STRAFE_MIN = 20;
	private static final int STRAFE_SPREAD = 20;
	/** The speed of a strafe step, as a skeleton has it. */
	private static final float STRAFE_SPEED = 0.5F;
	/** After a bite the wolf walks back until the target is this part of the range away. */
	private static final double RETREAT_TO = 0.5D;
	/** The wolf looks this far ahead of a step to check the ground, in blocks. */
	private static final double LOOK_AHEAD = 0.8D;

	private boolean backwards;
	/** True after a bite, until the wolf walks back to a safe distance. */
	private boolean retreating;
	private boolean clockwise;
	private int strafeTicks;

	public MangudaiRangedGoal(Wolf wolf, WolfMoveControl control) {
		super(wolf, control);
	}

	@Override
	protected boolean handles(MangudaiKind kind) {
		return kind != MangudaiKind.SPEAR && kind != MangudaiKind.NONE;
	}

	@Override
	protected void onStart() {
		this.strafeTicks = 0;
		this.retreating = false;
	}

	@Override
	protected void fight(LivingEntity target) {
		MangudaiKind kind = WolfHooks.of(this.wolf).mangudai.kind;
		double range = MangudaiTiming.range(kind);
		double distance = this.wolf.distanceTo(target);
		boolean sees = this.wolf.getSensing().hasLineOfSight(target);
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);

		if (distance > range || !sees) {
			// Out of range, or no clear line. Go to the target.
			this.retreating = false;
			if (this.pathCooldown <= 0) {
				this.wolf.getNavigation().moveTo(target, 1.0D);
				this.pathCooldown = PATH_TICKS;
			}
			return;
		}
		this.wolf.getNavigation().stop();
		// A target that is too close gets a bite, then the wolf walks back and the rider shoots again.
		if (!this.retreating && this.meleeCooldown <= 0 && this.wolf.isWithinMeleeAttackRange(target)
			&& this.wolf.level() instanceof ServerLevel level) {
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			this.wolf.doHurtTarget(level, target);
			this.meleeCooldown = MELEE_COOLDOWN;
			this.retreating = true;
		}
		if (this.retreating && distance >= range * RETREAT_TO) {
			this.retreating = false;
		}
		if (--this.strafeTicks <= 0) {
			this.strafeTicks = STRAFE_MIN + this.wolf.getRandom().nextInt(STRAFE_SPREAD);
			this.clockwise = this.wolf.getRandom().nextBoolean();
		}
		if (distance > range * FORWARD_AT) {
			this.backwards = false;
		} else if (distance < range * BACK_AT || this.retreating) {
			this.backwards = true;
		}
		float forward = this.backwards ? -STRAFE_SPEED : STRAFE_SPEED;
		// A positive side is to the left of the wolf, as in the spear goal.
		float side = this.clockwise ? STRAFE_SPEED : -STRAFE_SPEED;
		// A step never goes over an edge or into fire.
		Vec3 look = Vec3.directionFromRotation(0.0F, this.wolf.getYRot());
		Vec3 left = new Vec3(look.z, 0.0D, -look.x);
		Vec3 step = look.scale(forward).add(left.scale(side)).normalize().scale(LOOK_AHEAD);
		if (!SpearSpacingGoal.safe(this.wolf, this.wolf.position().add(step))) {
			this.clockwise = !this.clockwise;
			this.backwards = false;
			return;
		}
		this.wolf.lookAt(target, 30.0F, 30.0F);
		this.control.strafe(forward, side);
	}
}
