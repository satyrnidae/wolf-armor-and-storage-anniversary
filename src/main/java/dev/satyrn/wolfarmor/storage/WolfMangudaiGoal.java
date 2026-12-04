// A wolf with a Mangudai rider fights like a skeleton. It keeps its distance from the target, strafes to the sides and
// walks back if the target comes close. It goes to the target if the target is far. The rider does the shooting.
// With a spear rider the wolf charges instead: it runs at the target at 1.5 times the speed, the rider thrusts when the
// target is in reach, the wolf runs on past the target, then it goes to a new place and charges again.
// The goal is off if the wolf has a weapon of its own in the main hand that is not the source of the rider. That wolf
// fights in melee as before.
package dev.satyrn.wolfarmor.storage;

import java.util.EnumSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class WolfMangudaiGoal extends Goal {
	/** The wolf walks back if the target is closer than this part of the range. */
	private static final double BACK_AT = 0.25D;
	/** The wolf walks forward if the target is farther than this part of the range. */
	private static final double FORWARD_AT = 0.75D;
	/** The wolf keeps a strafe direction for 20 to 40 ticks, as a skeleton does. */
	private static final int STRAFE_MIN = 20;
	private static final int STRAFE_SPREAD = 20;
	/** The speed of a strafe step, as a skeleton has it. */
	private static final float STRAFE_SPEED = 0.5F;
	private static final int PATH_TICKS = 5;
	/** The ticks between two bites of the wolf. */
	private static final int MELEE_COOLDOWN = 20;
	/** After a bite the wolf walks back until the target is this part of the range away. */
	private static final double RETREAT_TO = 0.5D;
	/** The wolf looks this far ahead of a step to check the ground, in blocks. */
	private static final double LOOK_AHEAD = 0.8D;

	/** The speed of a charge against the normal speed. */
	private static final double CHARGE_SPEED = 1.5D;
	/** The wolf needs a run up. It goes back if it is nearer than this, in blocks. */
	private static final double MIN_RUN_UP = 6.0D;
	/** The wolf runs this far past the target, in blocks. */
	private static final double OVERSHOOT = 5.0D;
	/** The line of the charge stays when the target is nearer than this, in blocks. */
	private static final double LOCK_DISTANCE = 2.5D;
	/** The distance to the target at which a retreat ends, in blocks. */
	private static final double RETREAT_DISTANCE = 9.0D;
	private static final int MAX_CHARGE_TICKS = 60;
	private static final int MAX_RETREAT_TICKS = 80;
	private static final int DEFAULT_CONTACT_TICKS = 10;

	private enum Phase {
		RUN_UP, CHARGE, RETREAT
	}

	private final Wolf wolf;
	private Phase phase = Phase.RUN_UP;
	private Vec3 line = Vec3.ZERO;
	private Vec3 aim = Vec3.ZERO;
	private boolean locked;
	private int phaseTicks;
	private int thrustCooldown;
	private final WolfMoveControl control;
	private boolean backwards;
	/** True after a bite, until the wolf has walked back to a safe distance. */
	private boolean retreating;
	private int meleeCooldown;
	private boolean clockwise;
	private int strafeTicks;
	private int pathCooldown;

	public WolfMangudaiGoal(Wolf wolf, WolfMoveControl control) {
		this.wolf = wolf;
		this.control = control;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** True if the main hand holds a weapon that the rider does not use. */
	static boolean hasOwnWeapon(Wolf wolf, WolfData data) {
		ItemStack main = data.swapped ? data.stash : wolf.getMainHandItem();
		return !main.isEmpty() && main.has(DataComponents.WEAPON);
	}

	private boolean active() {
		WolfData data = WolfStorage.of(this.wolf);
		LivingEntity target = this.wolf.getTarget();
		return data.mangudai.present() && target != null && target.isAlive() && !this.wolf.isInSittingPose()
			&& !this.wolf.isPassenger() && !hasOwnWeapon(this.wolf, data);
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
	public void start() {
		this.wolf.setAggressive(true);
		this.strafeTicks = 0;
		this.pathCooldown = 0;
		this.retreating = false;
		this.meleeCooldown = 0;
		this.begin(Phase.RUN_UP);
	}

	@Override
	public void stop() {
		this.wolf.setSprinting(false);
		this.rest();
		this.wolf.setAggressive(false);
		this.wolf.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = this.wolf.getTarget();
		MangudaiKind kind = WolfStorage.of(this.wolf).mangudai.kind;
		if (target == null || kind == MangudaiKind.NONE) {
			return;
		}
		if (kind == MangudaiKind.SPEAR) {
			this.chargeTick(target);
			return;
		}
		double range = MangudaiTiming.range(kind);
		double distance = this.wolf.distanceTo(target);
		boolean sees = this.wolf.getSensing().hasLineOfSight(target);
		this.pathCooldown = Math.max(this.pathCooldown - 1, 0);
		this.meleeCooldown = Math.max(this.meleeCooldown - 1, 0);
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);

		if (distance > range || !sees) {
			// Out of range, or no clear line: go to the target.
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
		if (!WolfSpearGoal.safe(this.wolf,this.wolf.position().add(step))) {
			this.clockwise = !this.clockwise;
			this.backwards = false;
			return;
		}
		this.wolf.lookAt(target, 30.0F, 30.0F);
		this.control.strafe(forward, side);
	}

	private void begin(Phase next) {
		this.phase = next;
		this.phaseTicks = 0;
		this.pathCooldown = 0;
	}

	/** The spear of the rider is down. */
	private void rest() {
		MangudaiState state = WolfStorage.of(this.wolf).mangudai;
		if (state.kind == MangudaiKind.SPEAR && state.phase != MangudaiState.Phase.WAIT) {
			state.beginPhase(MangudaiState.Phase.WAIT, this.wolf.level().getGameTime(), 0);
		}
	}

	private double flatDistance(LivingEntity target) {
		double dx = target.getX() - this.wolf.getX();
		double dz = target.getZ() - this.wolf.getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}

	private void chargeTick(LivingEntity target) {
		this.phaseTicks++;
		this.pathCooldown = Math.max(this.pathCooldown - 1, 0);
		this.thrustCooldown = Math.max(this.thrustCooldown - 1, 0);
		this.meleeCooldown = Math.max(this.meleeCooldown - 1, 0);
		// A target that is in reach before the charge starts, for example one that caught up in the run up or that came in
		// from the side, gets a bite. Then the wolf goes back to a new place for the next run up.
		if (this.phase != Phase.CHARGE && this.meleeCooldown <= 0 && this.wolf.isWithinMeleeAttackRange(target)
			&& this.wolf.level() instanceof ServerLevel level) {
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			this.wolf.doHurtTarget(level, target);
			this.meleeCooldown = MELEE_COOLDOWN;
			this.begin(Phase.RETREAT);
		}
		switch (this.phase) {
			case RUN_UP -> this.runUp(target);
			case CHARGE -> this.charge(target);
			case RETREAT -> this.retreat(target);
		}
	}

	private void runUp(LivingEntity target) {
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = this.flatDistance(target);
		if (distance > MangudaiTiming.SPEAR_RANGE) {
			if (this.pathCooldown <= 0) {
				this.wolf.getNavigation().moveTo(target, 1.0D);
				this.pathCooldown = PATH_TICKS;
			}
		} else if (distance < MIN_RUN_UP) {
			this.begin(Phase.RETREAT);
		} else {
			// The wolf has its run up. The rider lowers the spear and the wolf runs.
			this.line = new Vec3(target.getX() - this.wolf.getX(), 0.0D, target.getZ() - this.wolf.getZ()).normalize();
			this.locked = false;
			this.wolf.setSprinting(true);
			WolfStorage.of(this.wolf).mangudai.beginPhase(MangudaiState.Phase.DRAW, this.wolf.level().getGameTime(),
				MAX_CHARGE_TICKS);
			this.begin(Phase.CHARGE);
		}
	}

	private void charge(LivingEntity target) {
		Vec3 toTarget = new Vec3(target.getX() - this.wolf.getX(), 0.0D, target.getZ() - this.wolf.getZ());
		if (!this.locked) {
			// The wolf follows the target until it is close or has passed it. Then the line stays.
			if (toTarget.length() < LOCK_DISTANCE || toTarget.dot(this.line) < 0.0D) {
				this.locked = true;
			} else {
				this.line = toTarget.normalize();
				this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
			}
			this.aim = new Vec3(target.getX(), this.wolf.getY(), target.getZ()).add(this.line.scale(OVERSHOOT));
		}
		if (this.pathCooldown <= 0) {
			this.wolf.getNavigation().moveTo(this.aim.x, this.aim.y, this.aim.z, CHARGE_SPEED);
			this.pathCooldown = PATH_TICKS;
		}
		if (this.thrustCooldown <= 0 && this.wolf.level() instanceof ServerLevel level) {
			WolfData data = WolfStorage.of(this.wolf);
			if (Mangudai.stab(this.wolf, level, data, target)) {
				KineticWeapon kinetic = Mangudai.held(this.wolf, data).get(DataComponents.KINETIC_WEAPON);
				this.thrustCooldown = kinetic == null ? DEFAULT_CONTACT_TICKS : kinetic.contactCooldownTicks();
			}
		}
		double toAim = this.wolf.position().subtract(this.aim).multiply(1.0D, 0.0D, 1.0D).length();
		boolean done = this.locked && (toAim < 1.5D || this.wolf.getNavigation().isDone());
		if (done || this.phaseTicks > MAX_CHARGE_TICKS) {
			this.wolf.setSprinting(false);
			this.rest();
			this.begin(Phase.RETREAT);
		}
	}

	private void retreat(LivingEntity target) {
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = this.flatDistance(target);
		if (this.phaseTicks == 1) {
			// A new place for the next run up, away from the target and on safe ground.
			Vec3 spot = null;
			for (int attempt = 0; attempt < 8 && spot == null; attempt++) {
				Vec3 candidate = LandRandomPos.getPosAway(this.wolf, Math.max(0.0D, RETREAT_DISTANCE - distance),
					Math.max(1.0D, RETREAT_DISTANCE + 2.0D - distance), 7, target.position());
				if (candidate != null && WolfSpearGoal.safe(this.wolf, candidate)) {
					spot = candidate;
				}
			}
			if (spot != null) {
				this.wolf.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
			}
		}
		if (distance >= RETREAT_DISTANCE || this.wolf.getNavigation().isDone() && this.phaseTicks > 5
			|| this.phaseTicks > MAX_RETREAT_TICKS) {
			this.begin(Phase.RUN_UP);
		}
	}
}
