// The Copper Golem behavior that takes items from a sitting wolf with a copper chest. The wolf is a source only. The
// vanilla transport behavior delivers the item to a chest after the pickup. The golem never opens the wolf container,
// so the wolf stays as it is and no lid or chest sound plays.
package dev.satyrn.wolfarmor.world.entity.ai.behavior;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGolemClaims;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

public class PickUpFromWolf extends Behavior<CopperGolem> {
	/** The priority in the idle activity. The vanilla transport behavior has priority 0. */
	public static final int PRIORITY = -1;
	/** Ticks of a visit, from the arrival to the pickup. This is the visit time of the vanilla transport behavior. */
	public static final int VISIT_TICKS = 60;
	/** The tick of the visit at which the golem plays the get sound. */
	public static final int SOUND_TICK = 9;
	/** The most items that the golem takes. */
	public static final int MAX_ITEMS = 16;
	/** Search box of the vanilla transport behavior of a Copper Golem. */
	private static final int SEARCH_WIDTH = 32;
	private static final int SEARCH_HEIGHT = 8;
	/** Gap in blocks between the golem and the wolf at which a visit starts, and at which it may go on. */
	private static final double START_RANGE = 1.0;
	private static final double KEEP_RANGE = 2.0;
	/** Ticks between 2 searches for a wolf. */
	private static final int SCAN_INTERVAL = 10;
	/** Ticks of walking after which the golem gives up on a wolf. */
	private static final int MAX_TRAVEL_TICKS = 600;
	/** Ticks in a row without a path to the wolf after which the golem gives up on it. */
	private static final int MAX_BLOCKED_TICKS = 40;
	/** Cooldown that stops the vanilla transport behavior and holds it while this behavior runs. */
	private static final int HOLD_TRANSPORT_TICKS = 2;

	private Wolf target;
	private boolean arrived;
	private boolean finished;
	private boolean tookItems;
	private int visitTicks;
	private int travelTicks;
	private int blockedTicks;
	private long nextScan;

	public PickUpFromWolf() {
		super(ImmutableMap.of(
			MemoryModuleType.VISITED_BLOCK_POSITIONS, MemoryStatus.REGISTERED,
			MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS, MemoryStatus.REGISTERED,
			MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, MemoryStatus.VALUE_ABSENT,
			MemoryModuleType.IS_PANICKING, MemoryStatus.VALUE_ABSENT));
	}

	/** Returns the idle activity with this behavior before the first behavior of the vanilla activity. */
	public static ActivityData<CopperGolem> addTo(ActivityData<CopperGolem> idle) {
		ImmutableList.Builder<Pair<Integer, ? extends BehaviorControl<? super CopperGolem>>> pairs = ImmutableList.builder();
		pairs.add(Pair.of(PRIORITY, new PickUpFromWolf()));
		pairs.addAll(idle.behaviorPriorityPairs());
		return ActivityData.create(idle.activityType(), pairs.build(), idle.conditions(), idle.memoriesToEraseWhenStopped());
	}

	/** True if a wolf with these values is a source of items for a golem. */
	public static boolean isTarget(boolean tame, boolean alive, boolean sitting, boolean chest, ChestVariant variant,
		boolean hasItems, boolean menuOpen) {
		return tame && alive && sitting && chest && variant == ChestVariant.COPPER && hasItems && !menuOpen;
	}

	public static boolean isTarget(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		return isTarget(wolf.isTame(), wolf.isAlive(), wolf.isInSittingPose(), data.hasChest(), ChestVariant.of(data),
			!data.inventory().isEmpty(), data.inventory().isOpen());
	}

	/** Removes up to 16 items of the first non-empty stack and returns them. Same rule as the vanilla pickup. */
	public static ItemStack take(Container container) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty()) {
				return container.removeItem(slot, Math.min(stack.getCount(), MAX_ITEMS));
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, CopperGolem golem) {
		long now = level.getGameTime();
		if (now < this.nextScan || !WolfConfig.golemPickup || golem.isLeashed() || golem.isPassenger()
			|| !golem.getMainHandItem().isEmpty() || golem.getState() != CopperGolemState.IDLE) {
			return false;
		}
		this.nextScan = now + SCAN_INTERVAL;
		Wolf wolf = this.findWolf(level, golem);
		if (wolf == null || !WolfGolemClaims.claim(wolf.getUUID(), golem.getUUID(), now)) {
			return false;
		}
		this.target = wolf;
		return true;
	}

	@Override
	protected void start(ServerLevel level, CopperGolem golem, long timestamp) {
		this.arrived = false;
		this.finished = false;
		this.tookItems = false;
		this.visitTicks = 0;
		this.travelTicks = 0;
		this.blockedTicks = 0;
		this.holdTransport(golem);
	}

	@Override
	protected boolean timedOut(long timestamp) {
		return false;
	}

	@Override
	protected boolean canStillUse(ServerLevel level, CopperGolem golem, long timestamp) {
		return !this.finished && this.target != null && WolfConfig.golemPickup && !golem.isLeashed()
			&& !golem.isPassenger() && golem.getMainHandItem().isEmpty() && !golem.getBrain().hasMemoryValue(MemoryModuleType.IS_PANICKING)
			&& this.travelTicks <= MAX_TRAVEL_TICKS && this.blockedTicks <= MAX_BLOCKED_TICKS && isTarget(this.target)
			&& WolfGolemClaims.claim(this.target.getUUID(), golem.getUUID(), timestamp);
	}

	@Override
	protected void tick(ServerLevel level, CopperGolem golem, long timestamp) {
		this.holdTransport(golem);
		stopStroll(level, golem, timestamp);
		if (!this.arrived) {
			if (withinReach(golem, this.target, START_RANGE)) {
				this.arrived = true;
				this.visitTicks = 0;
				return;
			}
			this.travelTicks++;
			Path path = golem.getNavigation().getPath();
			this.blockedTicks = path == null || path.isDone() || !path.canReach() ? this.blockedTicks + 1 : 0;
			BehaviorUtils.setWalkAndLookTargetMemories(golem, this.target, 1.0F, 0);
			return;
		}
		if (!withinReach(golem, this.target, KEEP_RANGE)) {
			// The wolf moved or the golem slid away. Walk again, as the vanilla behavior does.
			this.arrived = false;
			golem.setState(CopperGolemState.IDLE);
			return;
		}
		this.visitTicks++;
		BehaviorUtils.lookAtEntity(golem, this.target);
		stopInPlace(golem);
		if (this.visitTicks == 1) {
			golem.setState(CopperGolemState.GETTING_ITEM);
		}
		if (this.visitTicks == SOUND_TICK) {
			golem.playSound(SoundEvents.COPPER_GOLEM_ITEM_GET);
		}
		if (this.visitTicks >= VISIT_TICKS) {
			this.pickUp(golem);
			this.finished = true;
		}
	}

	@Override
	protected void stop(ServerLevel level, CopperGolem golem, long timestamp) {
		if (this.target != null) {
			WolfGolemClaims.release(this.target.getUUID(), golem.getUUID());
			if (!this.tookItems) {
				// A failed visit must not repeat at once. The memory also makes the golem skip this wolf.
				this.remember(level, golem);
			}
		}
		golem.setState(CopperGolemState.IDLE);
		golem.getNavigation().stop();
		this.target = null;
		this.arrived = false;
	}

	/** At the end of the visit the wolf must still qualify and be near. Else the golem takes nothing. */
	private void pickUp(CopperGolem golem) {
		if (!isTarget(this.target) || !withinReach(golem, this.target, KEEP_RANGE)) {
			return;
		}
		WolfData data = WolfHooks.of(this.target);
		ItemStack taken = take(data.inventory());
		if (taken.isEmpty()) {
			return;
		}
		golem.setItemSlot(EquipmentSlot.MAINHAND, taken);
		golem.setGuaranteedDrop(EquipmentSlot.MAINHAND);
		data.inventory().setChanged();
		this.tookItems = true;
		// The vanilla pickup clears the same memories, so the delivery starts with a fresh search.
		golem.getBrain().eraseMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS);
		golem.getBrain().eraseMemory(MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS);
	}

	private void remember(ServerLevel level, CopperGolem golem) {
		Set<GlobalPos> visited = new HashSet<>(
			golem.getBrain().getMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS).orElse(Set.of()));
		visited.add(new GlobalPos(level.dimension(), this.target.blockPosition()));
		golem.getBrain().setMemoryWithExpiry(MemoryModuleType.VISITED_BLOCK_POSITIONS, visited, 6000L);
	}

	/** The cooldown memory stops the vanilla transport behavior. The cooldown counts down once this behavior stops. */
	private void holdTransport(CopperGolem golem) {
		golem.getBrain().setMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, HOLD_TRANSPORT_TICKS);
	}

	/**
	 * The held cooldown also fits the entry condition of the vanilla idle stroll. A stroll that runs would set a walk
	 * target that competes with the visit, so the golem stops it at each tick.
	 */
	@SuppressWarnings("deprecation")
	private static void stopStroll(ServerLevel level, CopperGolem golem, long timestamp) {
		for (BehaviorControl<? super CopperGolem> running : golem.getBrain().getRunningBehaviors()) {
			if (running instanceof RunOne) {
				running.doStop(level, golem, timestamp);
			}
		}
	}

	/** The nearest wolf that is a target, that has a path, and that is not farther than the nearest copper chest. */
	private Wolf findWolf(ServerLevel level, CopperGolem golem) {
		AABB area = searchArea(golem);
		List<Wolf> wolves = new ArrayList<>(level.getEntitiesOfClass(Wolf.class, area, wolf ->
			area.contains(wolf.getX(), wolf.getY(), wolf.getZ()) && isTarget(wolf) && !this.visited(level, golem, wolf)
				&& !WolfGolemClaims.isClaimedByOther(wolf.getUUID(), golem.getUUID(), level.getGameTime())));
		if (wolves.isEmpty()) {
			return null;
		}
		wolves.sort(Comparator.comparingDouble(golem::distanceToSqr));
		double chest = nearestChestDistanceSqr(level, golem, area);
		for (Wolf wolf : wolves) {
			if (golem.distanceToSqr(wolf) > chest) {
				return null;
			}
			Path path = golem.getNavigation().createPath(wolf, 0);
			if (path != null && path.canReach()) {
				return wolf;
			}
		}
		return null;
	}

	private boolean visited(ServerLevel level, CopperGolem golem, Wolf wolf) {
		return golem.getBrain().getMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS).orElse(Set.of())
			.contains(new GlobalPos(level.dimension(), wolf.blockPosition()));
	}

	/**
	 * The squared distance to the nearest copper chest block that the golem can take items from. An empty, blocked or
	 * locked chest does not count.
	 */
	private static double nearestChestDistanceSqr(ServerLevel level, CopperGolem golem, AABB area) {
		Set<GlobalPos> visited = golem.getBrain().getMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS).orElse(Set.of());
		Set<GlobalPos> unreachable =
			golem.getBrain().getMemory(MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS).orElse(Set.of());
		// The transport behavior marks a chest as visited when it starts to walk there. That chest still counts.
		BlockPos heading = golem.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
			.map(walk -> walk.getTarget().currentBlockPosition()).orElse(null);
		double nearest = Double.MAX_VALUE;
		for (ChunkPos chunkPos : ChunkPos.rangeClosed(ChunkPos.containing(golem.blockPosition()), SEARCH_WIDTH / 16 + 1).toList()) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
			if (chunk == null) {
				continue;
			}
			for (BlockEntity entity : chunk.getBlockEntities().values()) {
				if (!(entity instanceof ChestBlockEntity chest) || !chest.getBlockState().is(BlockTags.COPPER_CHESTS)) {
					continue;
				}
				BlockPos pos = chest.getBlockPos();
				GlobalPos global = new GlobalPos(level.dimension(), pos);
				if (area.contains(pos.getX(), pos.getY(), pos.getZ()) && !chest.isLocked()
					&& (!visited.contains(global) || pos.equals(heading)) && !unreachable.contains(global)
					&& !ChestBlock.isChestBlockedAt(level, pos) && hasItems(level, chest)) {
					nearest = Math.min(nearest, pos.distToCenterSqr(golem.position()));
				}
			}
		}
		return nearest;
	}

	/** True if the chest, or the double chest that it is a part of, has an item. */
	private static boolean hasItems(ServerLevel level, ChestBlockEntity chest) {
		TransportItemTarget source = TransportItemTarget.tryCreatePossibleTarget(chest, level);
		return source != null && !source.container().isEmpty();
	}

	private static AABB searchArea(CopperGolem golem) {
		return new AABB(golem.blockPosition()).inflate(SEARCH_WIDTH, SEARCH_HEIGHT, SEARCH_WIDTH);
	}

	private static boolean withinReach(CopperGolem golem, Wolf wolf, double range) {
		return golem.getBoundingBox().intersects(wolf.getBoundingBox().inflate(range, 0.5, range));
	}

	private static void stopInPlace(CopperGolem golem) {
		golem.getNavigation().stop();
		golem.setXxa(0.0F);
		golem.setYya(0.0F);
		golem.setSpeed(0.0F);
		golem.setDeltaMovement(0.0, golem.getDeltaMovement().y, 0.0);
		golem.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
	}
}
