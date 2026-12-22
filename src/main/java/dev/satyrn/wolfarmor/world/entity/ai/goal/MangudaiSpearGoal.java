// The fight of a wolf with a spear rider. The wolf charges. It runs at the target at 1.5 times the speed. The rider
// thrusts when the target is in reach. The wolf runs on past the target, then goes to a new place and charges again. If
// the wolf cannot charge, it strafes and stabs until the spear attacks once, then it checks for a charge again. The
// goal blocks the follow goal, so it teleports the wolf to the owner.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiTiming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MangudaiSpearGoal extends MangudaiGoal {
	/** The speed of a charge against the normal speed. */
	private static final double CHARGE_SPEED = 1.5D;
	/** The wolf needs a run up. It goes back if it is nearer than this, in blocks. */
	private static final double MIN_RUN_UP = 6.0D;
	/** The wolf runs this far past the target, in blocks. */
	private static final double OVERSHOOT = 5.0D;
	/** The line of the charge stays when the target is nearer than this, in blocks. */
	private static final double LOCK_DISTANCE = 2.5D;
	/** The radius of the arc that a charging wolf can turn on at the reference speed, in blocks. */
	private static final double TURN_RADIUS = 2.0D;
	/** The speed in blocks per tick of a full charge. The arc has its radius at this speed. */
	private static final double REF_SPEED = 0.35D;
	/** The speed in blocks per tick under which the turn rate stops growing. */
	private static final double MIN_TURN_SPEED = 0.2D;
	/** The wolf does not charge at a target that is higher than this above it, in blocks. */
	private static final double HIGH_TARGET = 1.0D;
	/** The same limit for a target that is off the ground. A jump of the target does not reach it. */
	private static final double HIGH_AIRBORNE = 2.0D;
	/** The wolf turns to the target before a charge until it is within this angle of it, in degrees. */
	private static final float FACE_ANGLE = 8.0F;
	/** The wolf strafes and stabs if it cannot face the target in this many ticks. */
	private static final int MAX_TURN_TICKS = 20;
	/** The wolf drops the target if the spear has not attacked in this many ticks of strafing and stabbing. */
	private static final int MAX_STAB_TICKS = 200;
	/** A path that ends this far below the target or lower is not used for a charge or a retreat, in blocks. */
	private static final double LOW_END = 1.0D;
	/** The distance to the target at which a retreat ends, in blocks. */
	private static final double RETREAT_DISTANCE = 9.0D;
	/** The length of the thrust of the rider in ticks. The spear slides out and back. */
	private static final int THRUST_TICKS = 8;
	/** The blocks above and below the wolf that the search for the ground at the aim point covers. */
	private static final int GROUND_UP = 1;
	private static final int GROUND_DOWN = 16;
	/** The wolf looks at least this far ahead for a block to jump, in blocks. */
	private static final double JUMP_LOOK = 0.6D;
	private static final double JUMP_LOOK_MAX = 2.5D;
	/** The ticks that a jump needs to rise one block. The look ahead is the distance that the wolf runs in them. */
	private static final double JUMP_TICKS = 6.0D;
	private static final int MAX_CHARGE_TICKS = 60;
	private static final int MAX_RETREAT_TICKS = 80;
	private static final int DEFAULT_CONTACT_TICKS = 10;

	private enum Phase {
		RUN_UP, CHARGE, RETREAT
	}

	private Phase phase = Phase.RUN_UP;
	private Vec3 line = Vec3.ZERO;
	private Vec3 aim = Vec3.ZERO;
	private boolean locked;
	private int phaseTicks;
	/** The ticks that the wolf has turned on the spot before a charge. */
	private int turnTicks;
	private int thrustCooldown;
	/** True while the wolf strafes and stabs. It does this when it cannot charge, until the spear attacks once. */
	private boolean stabbing;
	/** The ticks that the wolf has strafed and stabbed without an attack. */
	private int stabTicks;
	/** The direction of the current strafe step, or null. */
	private Vec3 stepDirection;
	private int stepTicks;

	public MangudaiSpearGoal(Wolf wolf, WolfMoveControl control) {
		super(wolf, control);
	}

	@Override
	protected boolean handles(MangudaiKind kind) {
		return kind == MangudaiKind.SPEAR;
	}

	@Override
	protected void onStart() {
		this.stabbing = false;
		this.begin(Phase.RUN_UP);
	}

	@Override
	protected void onStop() {
		this.wolf.setSprinting(false);
		this.rest();
		this.control.limitTurn(0.0F);
	}

	private void begin(Phase next) {
		this.phase = next;
		if (next != Phase.CHARGE) {
			this.control.limitTurn(0.0F);
		}
		this.phaseTicks = 0;
		this.turnTicks = 0;
		this.pathCooldown = 0;
	}

	/** The spear of the rider is down. */
	private void rest() {
		MangudaiState state = WolfHooks.of(this.wolf).mangudai;
		if (state.kind == MangudaiKind.SPEAR && state.phase != MangudaiState.Phase.WAIT) {
			state.beginPhase(MangudaiState.Phase.WAIT, this.wolf.level().getGameTime(), 0);
		}
	}

	/**
	 * The distance to the owner at which the wolf teleports to the owner, in blocks. This goal blocks the follow goal, so
	 * the vanilla teleport at 12 blocks cannot run. The radius is just under the simulation distance, so the wolf stays in
	 * a chunk that the server ticks.
	 */
	private double teleportRadius() {
		int chunks = ((ServerLevel) this.wolf.level()).getServer().getPlayerList().getSimulationDistance();
		return Math.max(12.0D, chunks * 16.0D - 16.0D);
	}

	@Override
	protected void fight(LivingEntity target) {
		LivingEntity owner = this.wolf.getOwner();
		if (owner != null && !this.wolf.unableToMoveToOwner() && this.wolf.level() instanceof ServerLevel
			&& this.wolf.distanceToSqr(owner) >= this.teleportRadius() * this.teleportRadius()) {
			this.wolf.tryToTeleportToOwner();
			this.wolf.getNavigation().stop();
		}
		this.phaseTicks++;
		this.thrustCooldown = Math.max(this.thrustCooldown - 1, 0);
		this.endThrust();
		if (this.phase == Phase.RETREAT && this.phaseTicks > 5 && this.wolf.getNavigation().isDone()
			&& this.flatDistance(target) < MIN_RUN_UP) {
			// The retreat made no room for a run up.
			this.cannotCharge();
		}
		if (this.stabbing && this.phase != Phase.CHARGE) {
			// The wolf strafes and stabs, as a wolf with a spear in its mouth does. After one attack it checks for a charge.
			if (++this.stabTicks > MAX_STAB_TICKS) {
				// The spear never reached the target. The wolf drops the target, so other goals can run.
				this.stabbing = false;
				this.wolf.setTarget(null);
				return;
			}
			this.strafeStab(target);
			return;
		}
		this.stepDirection = null;
		if (this.phase != Phase.CHARGE && this.wolf.onGround() && (target.onGround()
			? target.getY() > this.wolf.getY() + HIGH_TARGET : target.getY() > this.wolf.getY() + HIGH_AIRBORNE)) {
			// A charge cannot go up to the target. The wolf goes to the target and stabs.
			this.cannotCharge();
			this.strafeStab(target);
			return;
		}
		// A target that is in reach before the charge starts gets a bite. An example is a target that caught up in the run up
		// or came in from the side. Then the wolf goes back to a new place for the next run up.
		if (this.phase != Phase.CHARGE && this.meleeCooldown <= 0 && this.wolf.isWithinMeleeAttackRange(target)
			&& this.wolf.level() instanceof ServerLevel level) {
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			this.wolf.doHurtTarget(level, target);
			this.thrust();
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
				if (!this.wolf.getNavigation().moveTo(target, 1.0D)) {
					this.cannotCharge();
				}
				this.pathCooldown = PATH_TICKS;
			}
		} else if (distance < MIN_RUN_UP) {
			this.begin(Phase.RETREAT);
		} else if (this.angleTo(target) > FACE_ANGLE) {
			// The turn limit of the charge makes a wide circle, so the wolf turns on the spot before it runs.
			if (++this.turnTicks > MAX_TURN_TICKS) {
				this.cannotCharge();
				return;
			}
			this.wolf.getNavigation().stop();
			this.wolf.lookAt(target, 30.0F, 30.0F);
		} else {
			// The wolf has its run up. The rider lowers the spear and the wolf runs.
			this.line = new Vec3(target.getX() - this.wolf.getX(), 0.0D, target.getZ() - this.wolf.getZ()).normalize();
			this.locked = false;
			this.wolf.setSprinting(true);
			WolfHooks.of(this.wolf).mangudai.beginPhase(MangudaiState.Phase.DRAW, this.wolf.level().getGameTime(),
				MAX_CHARGE_TICKS);
			this.begin(Phase.CHARGE);
		}
	}

	/** The angle in degrees between the facing of the wolf and the direction to the target. */
	private float angleTo(LivingEntity target) {
		double dx = target.getX() - this.wolf.getX();
		double dz = target.getZ() - this.wolf.getZ();
		float want = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		return Math.abs(Mth.wrapDegrees(want - this.wolf.getYRot()));
	}

	private void charge(LivingEntity target) {
		// The radius of the arc grows with the square of the speed, so the turn rate falls as the wolf runs faster.
		double speed = Math.max(this.wolf.getDeltaMovement().horizontalDistance(), MIN_TURN_SPEED);
		this.control.limitTurn((float) Math.toDegrees(REF_SPEED * REF_SPEED / (TURN_RADIUS * speed)));
		Vec3 toTarget = new Vec3(target.getX() - this.wolf.getX(), 0.0D, target.getZ() - this.wolf.getZ());
		if (!this.locked) {
			// The wolf follows the target until it is close or passes it. Then the line stays.
			if (toTarget.length() < LOCK_DISTANCE || toTarget.dot(this.line) < 0.0D) {
				this.locked = true;
			} else {
				this.line = toTarget.normalize();
				this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
			}
			this.aim = new Vec3(target.getX(), this.wolf.getY(), target.getZ()).add(this.line.scale(OVERSHOOT));
		}
		this.jumpStep();
		if (this.pathCooldown <= 0) {
			// The ground at the aim point can be lower or higher than the wolf, so the path aims at the ground there.
			this.aim = new Vec3(this.aim.x, this.groundY(this.aim), this.aim.z);
			if (!this.wolf.getNavigation().moveTo(this.aim.x, this.aim.y, this.aim.z, CHARGE_SPEED)
				|| this.endsLow(target, this.pathEndY(this.aim.y))) {
				this.wolf.setSprinting(false);
				this.rest();
				this.begin(Phase.RETREAT);
				this.cannotCharge();
				return;
			}
			this.pathCooldown = PATH_TICKS;
		}
		if (this.thrustCooldown <= 0 && this.wolf.level() instanceof ServerLevel level) {
			WolfData data = WolfHooks.of(this.wolf);
			if (Mangudai.stab(this.wolf, level, data, target)) {
				this.thrust();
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

	/** The height of the last node of the path of the wolf, or the fallback if the wolf has no path. */
	private double pathEndY(double fallback) {
		Path path = this.wolf.getNavigation().getPath();
		return path == null || path.getEndNode() == null ? fallback : path.getEndNode().y;
	}

	/** True if the wolf would end up one block or more below the target. */
	private boolean endsLow(LivingEntity target, double endY) {
		return endY <= target.getY() - LOW_END;
	}

	/** The height of the ground below the point, found from a few blocks above the wolf. The wolf height if none. */
	private double groundY(Vec3 point) {
		Level level = this.wolf.level();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(point.x, this.wolf.getY() + GROUND_UP, point.z);
		for (int i = 0; i < GROUND_UP + GROUND_DOWN; i++, pos.move(0, -1, 0)) {
			if (standable(level, pos)
				&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
				&& level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()) {
				return pos.getY() + 1.0D;
			}
		}
		return this.wolf.getY();
	}

	/** True if the wolf can stand on the block. A block without a collision shape, or a harmful block, is not ground. */
	private static boolean standable(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.getCollisionShape(level, pos).isEmpty() && !state.is(Blocks.MAGMA_BLOCK)
			&& !state.is(Blocks.CACTUS) && !state.is(BlockTags.FIRE) && !state.is(BlockTags.CAMPFIRES);
	}

	/** The wolf jumps if a block of one step blocks the way ahead and the space above it is free. */
	private void jumpStep() {
		Vec3 motion = this.wolf.getDeltaMovement();
		Vec3 ahead = motion.horizontalDistanceSqr() > 1.0E-4D ? new Vec3(motion.x, 0.0D, motion.z).normalize() : this.line;
		// The jump takes ticks to rise, so the look grows with the speed.
		double look = Math.min(Math.max(motion.horizontalDistance() * JUMP_TICKS, JUMP_LOOK), JUMP_LOOK_MAX);
		AABB box = this.wolf.getBoundingBox().expandTowards(ahead.scale(look));
		Level level = this.wolf.level();
		if (this.wolf.onGround() && (this.wolf.horizontalCollision || !level.noCollision(this.wolf, box))
			&& level.noCollision(this.wolf, box.move(0.0D, 1.0D, 0.0D))) {
			this.wolf.getJumpControl().jump();
		}
	}

	/** The rider thrusts the spear. The pose shows the charge arms and a spear that slides out. */
	private void thrust() {
		WolfHooks.of(this.wolf).mangudai.beginPhase(MangudaiState.Phase.HOLD, this.wolf.level().getGameTime(),
			THRUST_TICKS);
	}

	/** After the thrust the pose goes back to the charge, or to the idle pose if the wolf does not charge. */
	private void endThrust() {
		MangudaiState state = WolfHooks.of(this.wolf).mangudai;
		long now = this.wolf.level().getGameTime();
		if (state.kind == MangudaiKind.SPEAR && state.phase == MangudaiState.Phase.HOLD
			&& now >= state.phaseStart + state.phaseLength) {
			if (this.phase == Phase.CHARGE) {
				state.beginPhase(MangudaiState.Phase.DRAW, now, MAX_CHARGE_TICKS);
			} else {
				state.beginPhase(MangudaiState.Phase.WAIT, now, 0);
			}
		}
	}

	/** The wolf has no path for a charge. It strafes and stabs until the spear attacks once. */
	private void cannotCharge() {
		this.stabbing = true;
		this.stabTicks = 0;
		this.stepDirection = null;
		this.stepTicks = 0;
	}

	/** Steps back or to the side with the face to the target, and attacks with the spear when the target is in reach. */
	private void strafeStab(LivingEntity target) {
		ItemStack spear = Mangudai.held(this.wolf, WolfHooks.of(this.wolf));
		AttackRange range = spear.get(DataComponents.ATTACK_RANGE);
		double min = range == null ? 0.0D : range.effectiveMinRange(this.wolf);
		double gap = SpearSpacingGoal.gap(this.wolf.getBoundingBox(), target.getBoundingBox());
		this.wolf.lookAt(target, 30.0F, 30.0F);
		if (gap < min + SpearSpacingGoal.TOO_CLOSE) {
			// Too close for the spear. Step back or to the side with the face to the target.
			this.wolf.getNavigation().stop();
			if (--this.stepTicks <= 0 || this.stepDirection == null || !SpearSpacingGoal.safe(this.wolf,
				this.wolf.position().add(this.stepDirection.scale(SpearSpacingGoal.LOOK_AHEAD)))) {
				this.stepDirection = SpearSpacingGoal.chooseStep(this.wolf, target, Vec3.ZERO);
				this.stepTicks = SpearSpacingGoal.STEP_TICKS;
			}
			if (this.stepDirection != null) {
				SpearSpacingGoal.strafe(this.wolf, this.control, this.stepDirection);
			}
		} else if (gap > min + SpearSpacingGoal.TOO_FAR) {
			// Out of hit distance. Walk to the target.
			if (this.pathCooldown <= 0) {
				this.wolf.getNavigation().moveTo(target, 1.0D);
				this.pathCooldown = PATH_TICKS;
			}
		} else {
			this.wolf.getNavigation().stop();
		}
		boolean inRange = this.wolf.isWithinMeleeAttackRange(target)
			|| range != null && range.isInRange(this.wolf, target.getBoundingBox(), 0.0D);
		if (this.meleeCooldown <= 0 && inRange && this.wolf.getSensing().hasLineOfSight(target)
			&& this.wolf.level() instanceof ServerLevel level) {
			this.meleeCooldown = MELEE_COOLDOWN;
			this.thrust();
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			boolean hit = this.wolf.doHurtTarget(level, target);
			PiercingWeapon piercing = spear.get(DataComponents.PIERCING_WEAPON);
			if (piercing != null) {
				if (hit) {
					piercing.makeHitSound(this.wolf);
				}
				piercing.makeSound(this.wolf);
			}
			// The spear attacked, so the wolf checks for a charge.
			this.stabbing = false;
			this.begin(Phase.RUN_UP);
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
				if (candidate != null && !this.endsLow(target, candidate.y) && SpearSpacingGoal.safe(this.wolf, candidate)) {
					spot = candidate;
				}
			}
			if (spot != null) {
				this.wolf.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
			} else {
				this.cannotCharge();
			}
		}
		if (distance >= RETREAT_DISTANCE || this.wolf.getNavigation().isDone() && this.phaseTicks > 5
			|| this.phaseTicks > MAX_RETREAT_TICKS) {
			this.begin(Phase.RUN_UP);
		}
	}
}
