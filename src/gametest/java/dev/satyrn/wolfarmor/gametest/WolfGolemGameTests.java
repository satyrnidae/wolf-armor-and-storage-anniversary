// Game tests of the Copper Golem pickup from a sitting wolf with a copper chest. A real server level runs each test.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGolemClaims;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemState;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class WolfGolemGameTests {
	/** The empty test structure has no blocks. This lays a stone floor at y 0, over 8 by 8 blocks. */
	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	/** A tamed wolf that sits with a copper chest. It holds the given stacks from slot 0. */
	private static Wolf sittingWolf(GameTestHelper helper, BlockPos pos, ItemStack... stacks) {
		Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
		Wolf wolf = helper.spawn(EntityTypes.WOLF, pos);
		wolf.tame(owner);
		WolfData data = WolfHooks.of(wolf);
		data.attachChest(new ItemStack(Items.COPPER_CHEST.weathering().unaffected()));
		for (int slot = 0; slot < stacks.length; slot++) {
			data.inventory().setItem(slot, stacks[slot]);
		}
		wolf.setOrderedToSit(true);
		wolf.setInSittingPose(true);
		return wolf;
	}

	/** Puts a chest block that the golem delivers to. The block entity is the container of the chest. */
	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	/** Puts a copper chest block, which is a source of the vanilla transport behavior. */
	private static ChestBlockEntity copperChest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.COPPER_CHEST.weathering().unaffected());
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	/** Fills 5 slots with cobblestone. A golem does not empty such a chest in the time of a test. */
	private static void stock(ChestBlockEntity chest) {
		for (int slot = 0; slot < 5; slot++) {
			chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
	}

	private static boolean claimed(GameTestHelper helper, Wolf wolf) {
		return WolfGolemClaims.isClaimedByOther(wolf.getUUID(), UUID.randomUUID(), helper.getLevel().getGameTime());
	}

	private static int count(Container container, Item item) {
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	/** Every item of a kind in the test area: the wolf, the chests, the golem hands and the dropped items. */
	private static int total(GameTestHelper helper, Item item, Wolf wolf, List<ChestBlockEntity> chests,
		List<CopperGolem> golems) {
		int sum = count(WolfHooks.of(wolf).inventory(), item);
		for (ChestBlockEntity chest : chests) {
			sum += count(chest, item);
		}
		for (CopperGolem golem : golems) {
			if (golem.getMainHandItem().is(item)) {
				sum += golem.getMainHandItem().getCount();
			}
		}
		AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
			if (entity.getItem().is(item)) {
				sum += entity.getItem().getCount();
			}
		}
		return sum;
	}

	@GameTest(maxTicks = 900)
	public void golemTakes16ItemsAndDeliversThemToAChest(GameTestHelper helper) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40),
			new ItemStack(Items.DIRT, 10));
		ChestBlockEntity chest = chest(helper, new BlockPos(6, 1, 6));
		helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3));
		helper.succeedWhen(() -> {
			helper.assertTrue(count(chest, Items.COBBLESTONE) == 16, "the chest has 16 cobblestone");
			helper.assertTrue(count(WolfHooks.of(wolf).inventory(), Items.COBBLESTONE) == 24,
				"the wolf has 24 cobblestone left");
			helper.assertTrue(count(WolfHooks.of(wolf).inventory(), Items.DIRT) == 10, "the wolf keeps the dirt");
		});
	}

	/** A golem near the wolf must take nothing for the changed wolf. The golem cooldown is at most 100 ticks. */
	private static void noVisit(GameTestHelper helper, int expected, Consumer<Wolf> change) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40));
		chest(helper, new BlockPos(6, 1, 6));
		CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3));
		change.accept(wolf);
		boolean[] visited = {false};
		helper.onEachTick(() -> visited[0] |= golem.getState() == CopperGolemState.GETTING_ITEM);
		helper.runAfterDelay(300, () -> {
			boolean untouched = count(WolfHooks.of(wolf).inventory(), Items.COBBLESTONE) == expected;
			boolean emptyHand = golem.getMainHandItem().isEmpty();
			boolean idle = golem.getState() == CopperGolemState.IDLE;
			WolfConfig.golemPickup = true;
			helper.assertTrue(untouched && emptyHand && idle && !visited[0], "the golem did not visit the wolf");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 320)
	public void aStandingWolfGetsNoVisit(GameTestHelper helper) {
		noVisit(helper, 40, wolf -> {
			wolf.setOrderedToSit(false);
			wolf.setInSittingPose(false);
		});
	}

	@GameTest(maxTicks = 320)
	public void anEmptyWolfGetsNoVisit(GameTestHelper helper) {
		noVisit(helper, 0, wolf -> WolfHooks.of(wolf).inventory().clearContent());
	}

	@GameTest(maxTicks = 320)
	public void aWolfWithAnOpenMenuGetsNoVisit(GameTestHelper helper) {
		Player viewer = helper.makeMockPlayer(GameType.SURVIVAL);
		noVisit(helper, 40, wolf -> WolfHooks.of(wolf).inventory().startOpen(viewer));
	}

	/**
	 * The test changes a server option for all levels, so it runs in an environment of its own. The game runs the
	 * tests of one environment together and the environments one after another.
	 */
	@GameTest(maxTicks = 320, environment = "wolfarmor-test:config_off")
	public void golemPickupOffGetsNoVisit(GameTestHelper helper) {
		noVisit(helper, 40, wolf -> WolfConfig.golemPickup = false);
	}

	/**
	 * A wolf is a source, so a golem visits it with no chest to deliver to. Vanilla does the same at a copper chest.
	 * The golem holds the items. The test removes every chest in range,
	 * so it runs in an environment of its own.
	 */
	@GameTest(maxTicks = 900, environment = "wolfarmor-test:no_destination")
	public void golemWithNoDestinationTakesFromTheWolfAndHoldsTheItems(GameTestHelper helper) {
		floor(helper);
		BlockPos center = helper.absolutePos(new BlockPos(3, 1, 3));
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-32, -8, -32), center.offset(32, 8, 32))) {
			BlockState state = helper.getLevel().getBlockState(pos);
			if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(BlockTags.COPPER_CHESTS)) {
				// An earlier batch can leave a chest in range. The block entity goes first, so no items drop.
				helper.getLevel().removeBlockEntity(pos);
				helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
		}
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40));
		CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3));
		helper.runAfterDelay(800, () -> {
			helper.assertTrue(golem.getMainHandItem().getCount() == 16
				&& count(WolfHooks.of(wolf).inventory(), Items.COBBLESTONE) == 24, "the golem holds 16 items");
			helper.succeed();
		});
	}

	/** A player opens the menu while a golem has its claim and visits. The golem takes nothing from the open wolf. */
	@GameTest(maxTicks = 420)
	public void aMenuOpenedDuringTheVisitStopsThePickup(GameTestHelper helper) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40));
		CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3));
		Player viewer = helper.makeMockPlayer(GameType.SURVIVAL);
		boolean[] opened = {false};
		helper.onEachTick(() -> {
			if (!opened[0] && golem.getState() == CopperGolemState.GETTING_ITEM) {
				WolfHooks.of(wolf).inventory().startOpen(viewer);
				opened[0] = true;
			}
		});
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(opened[0], "the golem started a visit");
			helper.assertTrue(count(WolfHooks.of(wolf).inventory(), Items.COBBLESTONE) == 40
				&& golem.getMainHandItem().isEmpty(), "the golem took nothing from the open wolf");
			helper.succeed();
		});
	}

	@SuppressWarnings("deprecation")
	@GameTest(maxTicks = 1600)
	public void twoGolemsShareOneWolfWithoutLosingOrCopyingItems(GameTestHelper helper) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 16),
			new ItemStack(Items.DIRT, 16), new ItemStack(Items.SAND, 16));
		// The vanilla golem places items only into an empty chest or into a chest with the same item.
		// 3 kinds need 3 chests.
		List<ChestBlockEntity> chests = List.of(chest(helper, new BlockPos(6, 1, 6)), chest(helper, new BlockPos(6, 1, 4)),
			chest(helper, new BlockPos(6, 1, 2)));
		List<CopperGolem> golems = List.of(helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 3)),
			helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(3, 1, 2)));
		List<Item> kinds = List.of(Items.COBBLESTONE, Items.DIRT, Items.SAND);
		helper.onEachTick(() -> {
			int visiting = 0;
			for (CopperGolem golem : golems) {
				if (golem.getState() == CopperGolemState.GETTING_ITEM) {
					visiting++;
				}
			}
			helper.assertTrue(visiting <= 1, "at most 1 golem visits the wolf");
			for (Item kind : kinds) {
				helper.assertTrue(total(helper, kind, wolf, chests, golems) == 16, "no " + kind + " is lost or copied");
			}
		});
		helper.succeedWhen(() -> {
			int delivered = chests.stream().mapToInt(chest -> count(chest, Items.COBBLESTONE) + count(chest, Items.DIRT)
				+ count(chest, Items.SAND)).sum();
			String state = "wolf " + WolfHooks.of(wolf).inventory().getItems() + ", chests " + delivered + ", golems "
				+ golems.stream().map(golem -> golem.getMainHandItem() + "/" + golem.getState() + "/"
					+ golem.getBrain().getRunningBehaviors()).toList();
			helper.assertTrue(WolfHooks.of(wolf).inventory().isEmpty()
				&& golems.stream().allMatch(golem -> golem.getMainHandItem().isEmpty()) && delivered == 48,
				"the golems moved all 48 items to the chests: " + state);
		});
	}

	/** The transport behavior stays in operation from one trip to the next. A closer wolf must still get a visit. */
	@GameTest(maxTicks = 900)
	public void golemLeavesAStockedCopperChestForACloserWolf(GameTestHelper helper) {
		floor(helper);
		stock(copperChest(helper, new BlockPos(6, 1, 1)));
		chest(helper, new BlockPos(1, 1, 6));
		helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(5, 1, 2));
		Wolf[] wolf = {null};
		helper.runAfterDelay(30, () -> wolf[0] = sittingWolf(helper, new BlockPos(1, 1, 4),
			new ItemStack(Items.DIRT, 16)));
		helper.succeedWhen(() -> helper.assertTrue(
			wolf[0] != null && count(WolfHooks.of(wolf[0]).inventory(), Items.DIRT) == 0, "the golem took the dirt"));
	}

	/** A golem that walks to a copper chest does not turn to a wolf that is farther than the chest. */
	@GameTest(maxTicks = 600)
	public void golemKeepsItsWayToACloserCopperChest(GameTestHelper helper) {
		floor(helper);
		stock(copperChest(helper, new BlockPos(5, 1, 1)));
		chest(helper, new BlockPos(6, 1, 6));
		sittingWolf(helper, new BlockPos(1, 1, 7), new ItemStack(Items.DIRT, 16));
		CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(1, 1, 1));
		Item[] first = {null};
		helper.onEachTick(() -> {
			if (first[0] == null && !golem.getMainHandItem().isEmpty()) {
				first[0] = golem.getMainHandItem().getItem();
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(first[0] == Items.COBBLESTONE,
			"the golem took from the chest first, not " + first[0]));
	}

	/** The copper chest is next to the golem. The wolf is at the far corner of the floor. */
	private static void visitPastCopperChest(GameTestHelper helper, Consumer<ChestBlockEntity> chestSetup) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(7, 1, 7), new ItemStack(Items.COBBLESTONE, 40));
		chestSetup.accept(copperChest(helper, new BlockPos(2, 1, 1)));
		helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(1, 1, 1));
		helper.succeedWhen(() -> helper.assertTrue(count(WolfHooks.of(wolf).inventory(), Items.COBBLESTONE) < 40,
			"the golem took from the wolf"));
	}

	@GameTest(maxTicks = 900)
	public void aCloserEmptyCopperChestDoesNotHideTheWolf(GameTestHelper helper) {
		visitPastCopperChest(helper, chest -> {
		});
	}

	@GameTest(maxTicks = 900)
	public void aCloserBlockedCopperChestDoesNotHideTheWolf(GameTestHelper helper) {
		visitPastCopperChest(helper, chest -> {
			stock(chest);
			helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);
		});
	}

	/**
	 * Makes the change at the first tick with a claim on the wolf. Runs the check some ticks later. A golem that
	 * finds no source at its spawn waits for the transport cooldown, so the tick of the claim is not fixed.
	 */
	private static void afterClaim(GameTestHelper helper, Wolf wolf, int delay, Runnable change, Runnable check) {
		int[] ticks = {-1};
		helper.onEachTick(() -> {
			if (ticks[0] < 0) {
				if (claimed(helper, wolf)) {
					ticks[0] = 0;
					change.run();
				}
			} else if (++ticks[0] == delay) {
				check.run();
				helper.succeed();
			}
		});
	}

	@GameTest(maxTicks = 600)
	public void aClosedPathEndsTheVisit(GameTestHelper helper) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40));
		helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(6, 1, 6));
		afterClaim(helper, wolf, 150, () -> {
			for (int x = 0; x <= 2; x++) {
				for (int z = 0; z <= 2; z++) {
					if (x != 1 || z != 1) {
						helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
						helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
					}
				}
			}
		}, () -> helper.assertFalse(claimed(helper, wolf), "the golem gave up the claim"));
	}

	@GameTest(maxTicks = 400)
	public void aRidingGolemEndsTheVisit(GameTestHelper helper) {
		floor(helper);
		Wolf wolf = sittingWolf(helper, new BlockPos(1, 1, 1), new ItemStack(Items.COBBLESTONE, 40));
		CopperGolem golem = helper.spawn(EntityTypes.COPPER_GOLEM, new BlockPos(6, 1, 6));
		afterClaim(helper, wolf, 10,
			() -> golem.startRiding(helper.spawn(EntityTypes.MINECART, new BlockPos(6, 1, 6))), () -> {
				helper.assertTrue(golem.isPassenger(), "the golem rides the minecart");
				helper.assertFalse(claimed(helper, wolf), "the golem gave up the claim");
			});
	}
}
