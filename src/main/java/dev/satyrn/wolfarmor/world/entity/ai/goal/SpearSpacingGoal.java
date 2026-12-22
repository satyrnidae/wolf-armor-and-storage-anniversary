// A wolf with a spear in the main hand keeps its distance from the target. The attack range of a spear has a minimum,
// so a bite from close range does not hit. The vanilla melee goal walks the wolf into the target, and the wolf never
// attacks. This goal holds the wolf at a gap of about 1 block from the target, then attacks as the melee goal does.
// The wolf attacks a target on lower ground, for example from a ledge.
// The wolf faces the target and steps back or to the side. A step never goes over an edge.
// It applies to every main hand item with a minimum attack range, and it does nothing for other items.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SpearSpacingGoal extends Goal {
	/** The wolf backs away if the gap is less than the minimum range plus this, in blocks. */
	static final double TOO_CLOSE = 0.15D;
	/** The wolf walks to the target if the gap is more than the minimum range plus this, in blocks. */
	static final double TOO_FAR = 0.6D;
	/** The distance of one step back, in blocks. */
	private static final double RETREAT_STEP = 1.5D;
	/** The turns from the direction away from the target, in degrees. The wolf tries them in this order. */
	private static final float[] TURNS = {0.0F, 45.0F, -45.0F, 90.0F, -90.0F, 135.0F, -135.0F};
	/** The most blocks that the wolf drops on a step. A larger drop counts as dangerous. */
	private static final int MAX_DROP = 1;
	/** The target counts as moving if it moves more than this in 1 tick, in blocks. */
	private static final double MOVING = 0.03D;
	private static final int ATTACK_TICKS = 20;
	private static final int PATH_TICKS = 5;
	/** The wolf keeps a step direction for this many ticks, so it does not change its mind each tick. */
	static final int STEP_TICKS = 10;
	/** The wolf looks this far ahead of a step to check the ground, in blocks. */
	static final double LOOK_AHEAD = 0.8D;

	private final Wolf wolf;
	private final WolfMoveControl control;
	/** The direction of the current step back, or null. */
	private Vec3 stepDirection;
	private int stepTicks;
	/** The place of the target at the last tick. The motion comes from it, as the server has no speed of a player. */
	private Vec3 lastTargetPos;
	/** The horizontal move of the target in the last tick. */
	private Vec3 targetMotion = Vec3.ZERO;
	private int attackCooldown;
	private int pathCooldown;

	public SpearSpacingGoal(Wolf wolf, WolfMoveControl control) {
		this.wolf = wolf;
		this.control = control;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** The attack range of the main hand item if it has a minimum, else null. */
	private AttackRange range() {
		AttackRange range = this.wolf.getMainHandItem().get(DataComponents.ATTACK_RANGE);
		return range != null && range.effectiveMinRange(this.wolf) > 0.0D ? range : null;
	}

	private boolean active() {
		LivingEntity target = this.wolf.getTarget();
		return target != null && target.isAlive() && !this.wolf.isInSittingPose() && !this.wolf.isPassenger()
			&& this.range() != null;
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
		this.attackCooldown = 0;
		this.pathCooldown = 0;
		this.lastTargetPos = null;
		this.targetMotion = Vec3.ZERO;
		this.stepDirection = null;
		this.stepTicks = 0;
	}

	@Override
	public void stop() {
		this.wolf.setAggressive(false);
		this.wolf.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	/**
	 * The gap between the two boxes in blocks. It is 0 if they overlap. The height counts. A target on lower ground is not
	 * in the attack box of the vanilla range check, and the wolf must reach it with the spear.
	 */
	static double gap(AABB a, AABB b) {
		double dx = Math.max(0.0D, Math.max(a.minX - b.maxX, b.minX - a.maxX));
		double dy = Math.max(0.0D, Math.max(a.minY - b.maxY, b.minY - a.maxY));
		double dz = Math.max(0.0D, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/**
	 * Chooses the direction to step back. If the target moves, the wolf tries first to go across the path of the target,
	 * on the side that is farther from the target. Then it tries to go straight away, then to turn to the sides, which
	 * walks it around the target. The goal refuses a direction if its spot or the middle of the step has no safe ground.
	 * Returns null if no direction is safe. The wolf then holds its place.
	 */
	static Vec3 chooseStep(Wolf wolf, LivingEntity target, Vec3 targetMotion) {
		Vec3 away = wolf.position().subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
		// The wolf is on the target. Any direction is good, so use the look direction reversed.
		Vec3 base = (away.lengthSqr() < 1.0E-4D ? wolf.getLookAngle().multiply(-1.0D, 0.0D, -1.0D) : away)
			.normalize();
		List<Vec3> directions = new ArrayList<>();
		if (targetMotion.lengthSqr() > MOVING * MOVING) {
			Vec3 side = new Vec3(-targetMotion.z, 0.0D, targetMotion.x).normalize();
			// The side with the larger part along the way away from the target comes first.
			directions.add(side.dot(base) >= 0.0D ? side : side.scale(-1.0D));
			directions.add(side.dot(base) >= 0.0D ? side.scale(-1.0D) : side);
		}
		for (float turn : TURNS) {
			double angle = Math.toRadians(turn);
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			directions.add(new Vec3(base.x * cos - base.z * sin, 0.0D, base.x * sin + base.z * cos));
		}
		for (Vec3 direction : directions) {
			if (safe(wolf, wolf.position().add(direction.scale(RETREAT_STEP)))
				&& safe(wolf, wolf.position().add(direction.scale(RETREAT_STEP / 2.0D)))) {
				return direction;
			}
		}
		return null;
	}

	/** Moves the wolf along a world direction for 1 tick. The wolf keeps its facing. It steps back or to the side. */
	static void strafe(Wolf wolf, WolfMoveControl control, Vec3 direction) {
		double yaw = Math.toRadians(wolf.getYRot());
		double forward = -Math.sin(yaw) * direction.x + Math.cos(yaw) * direction.z;
		double left = Math.cos(yaw) * direction.x + Math.sin(yaw) * direction.z;
		// The vanilla strafe speed applies.
		control.strafe((float) forward, (float) left);
	}

	/** True if the spot has solid ground at most {@link #MAX_DROP} blocks below it, and no liquid or fire in the way. */
	private boolean safe(Vec3 spot) {
		return safe(this.wolf, spot);
	}

	/**
	 * The path types that hurt a wolf that stands there, as the vanilla path finder knows them. They are cactus, berry
	 * bush, fire, lava, wither rose, dripstone, and the spots next to fire, lava and the damaging blocks.
	 */
	private static final Set<PathType> DANGEROUS = EnumSet.of(PathType.DAMAGING, PathType.DAMAGING_IN_NEIGHBOR,
		PathType.FIRE, PathType.FIRE_IN_NEIGHBOR, PathType.LAVA, PathType.DAMAGE_CAUTIOUS, PathType.POWDER_SNOW,
		PathType.ON_TOP_OF_POWDER_SNOW);

	/**
	 * True if a wolf must not step on the spot. The vanilla path type of the block says so, and so do campfires and magma.
	 */
	private static boolean dangerous(Mob mob, BlockPos pos) {
		return DANGEROUS.contains(WalkNodeEvaluator.getPathTypeStatic(mob, pos));
	}

	/** The same check for any goal that steps a wolf. */
	static boolean safe(Mob mob, Vec3 spot) {
		Level level = mob.level();
		BlockPos feet = BlockPos.containing(spot);
		for (int drop = 0; drop <= MAX_DROP; drop++) {
			BlockPos at = feet.below(drop);
			// The wolf falls through the blocks between the spot and the ground, so each one must be safe.
			BlockState inside = level.getBlockState(at);
			if (!inside.getFluidState().isEmpty() || dangerous(mob, at) || dangerous(mob, at.above())) {
				return false;
			}
			BlockPos support = at.below();
			BlockState ground = level.getBlockState(support);
			if (ground.isFaceSturdy(level, support, Direction.UP)) {
				return !ground.is(Blocks.MAGMA_BLOCK) && !ground.is(BlockTags.CAMPFIRES) && !ground.is(BlockTags.FIRE)
					&& !ground.is(Blocks.CACTUS) && !ground.is(Blocks.SWEET_BERRY_BUSH);
			}
		}
		return false;
	}

	@Override
	public void tick() {
		LivingEntity target = this.wolf.getTarget();
		AttackRange range = this.range();
		if (target == null || range == null) {
			return;
		}
		this.wolf.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (this.lastTargetPos != null) {
			this.targetMotion = target.position().subtract(this.lastTargetPos).multiply(1.0D, 0.0D, 1.0D);
		}
		this.lastTargetPos = target.position();
		double min = range.effectiveMinRange(this.wolf);
		double gap = gap(this.wolf.getBoundingBox(), target.getBoundingBox());
		this.attackCooldown = Math.max(this.attackCooldown - 1, 0);
		this.pathCooldown = Math.max(this.pathCooldown - 1, 0);

		if (gap < min + TOO_CLOSE) {
			// The wolf faces the target and steps back or to the side, so the spear stays pointed at the target.
			this.wolf.getNavigation().stop();
			this.wolf.lookAt(target, 30.0F, 30.0F);
			this.stepTicks--;
			if (this.stepDirection == null || this.stepTicks <= 0
				|| !this.safe(this.wolf.position().add(this.stepDirection.scale(LOOK_AHEAD)))) {
				this.stepDirection = chooseStep(this.wolf, target, this.targetMotion);
				this.stepTicks = STEP_TICKS;
			}
			if (this.stepDirection != null) {
				strafe(this.wolf, this.control, this.stepDirection);
			}
		} else if (gap > min + TOO_FAR) {
			if (this.pathCooldown <= 0) {
				this.wolf.getNavigation().moveTo(target, 1.0D);
				this.pathCooldown = PATH_TICKS;
			}
		} else {
			this.wolf.getNavigation().stop();
			this.wolf.lookAt(target, 30.0F, 30.0F);
		}

		// The vanilla check widens the box of the wolf on the sides only. A target below the wolf is out of it. So the check
		// of the spear decides as well. That check is the distance from the eye to the box of the target.
		boolean inRange = this.wolf.isWithinMeleeAttackRange(target)
			|| range.isInRange(this.wolf, target.getBoundingBox(), 0.0D);
		if (this.attackCooldown <= 0 && inRange && this.wolf.getSensing().hasLineOfSight(target)) {
			this.attackCooldown = ATTACK_TICKS;
			this.wolf.swingForAttack(InteractionHand.MAIN_HAND);
			boolean hit = this.wolf.doHurtTarget((ServerLevel) this.wolf.level(), target);
			// The sounds of the spear are in its piercing weapon component, as for a jab of a player.
			PiercingWeapon piercing = this.wolf.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
			if (piercing != null) {
				if (hit) {
					piercing.makeHitSound(this.wolf);
				}
				piercing.makeSound(this.wolf);
			}
		}
	}
}
