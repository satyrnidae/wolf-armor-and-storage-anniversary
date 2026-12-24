// Checks the plain rules of the golem pickup from a wolf. The target rule, the stack that the golem takes, and the
// brain that has the behavior before the vanilla transport behavior.
package dev.satyrn.wolfarmor.world.entity.ai.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.memory.MemoryMap;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemAi;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PickUpFromWolfTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// A stack needs bound components. The game binds them when it loads the data, which a unit test does not do.
		// Only the items of this class get them, because the registry is shared with the other test classes.
		bind(Items.COBBLESTONE);
		bind(Items.DIRT);
	}

	@SuppressWarnings("deprecation")
	private static void bind(Item item) {
		if (!item.builtInRegistryHolder().areComponentsBound()) {
			item.builtInRegistryHolder().bindComponents(DataComponents.COMMON_ITEM_COMPONENTS);
		}
	}

	@Test
	void onlyASittingTamedCopperWolfWithItemsIsATarget() {
		assertTrue(PickUpFromWolf.isTarget(true, true, true, true, ChestVariant.COPPER, true, false));
		assertFalse(PickUpFromWolf.isTarget(false, true, true, true, ChestVariant.COPPER, true, false), "wild");
		assertFalse(PickUpFromWolf.isTarget(true, false, true, true, ChestVariant.COPPER, true, false), "dead");
		assertFalse(PickUpFromWolf.isTarget(true, true, false, true, ChestVariant.COPPER, true, false), "standing");
		assertFalse(PickUpFromWolf.isTarget(true, true, true, false, ChestVariant.COPPER, true, false), "no chest");
		assertFalse(PickUpFromWolf.isTarget(true, true, true, true, ChestVariant.PLAIN, true, false), "plain");
		assertFalse(PickUpFromWolf.isTarget(true, true, true, true, ChestVariant.ENDER, true, false), "ender");
		assertFalse(PickUpFromWolf.isTarget(true, true, true, true, ChestVariant.COPPER, false, false), "empty");
		assertFalse(PickUpFromWolf.isTarget(true, true, true, true, ChestVariant.COPPER, true, true), "menu open");
	}

	@Test
	void takesUpTo16ItemsOfTheFirstNonEmptyStack() {
		SimpleContainer container = new SimpleContainer(27);
		container.setItem(2, new ItemStack(Items.COBBLESTONE, 40));
		container.setItem(5, new ItemStack(Items.DIRT, 10));
		ItemStack taken = PickUpFromWolf.take(container);
		assertEquals(Items.COBBLESTONE, taken.getItem());
		assertEquals(16, taken.getCount());
		assertEquals(24, container.getItem(2).getCount());
		assertEquals(10, container.getItem(5).getCount());
	}

	@Test
	void takesAShortStackWhole() {
		SimpleContainer container = new SimpleContainer(27);
		container.setItem(0, new ItemStack(Items.DIRT, 3));
		ItemStack taken = PickUpFromWolf.take(container);
		assertEquals(3, taken.getCount());
		assertTrue(container.isEmpty());
	}

	@Test
	void takesNothingFromAnEmptyContainer() {
		assertTrue(PickUpFromWolf.take(new SimpleContainer(27)).isEmpty());
	}

	@Test
	void brainHasThePickupBeforeTheTransport() throws Exception {
		Method vanilla = CopperGolemAi.class.getDeclaredMethod("initIdleActivity");
		vanilla.setAccessible(true);
		@SuppressWarnings("unchecked")
		ActivityData<CopperGolem> idle = (ActivityData<CopperGolem>) vanilla.invoke(null);
		ActivityData<CopperGolem> patched = PickUpFromWolf.addTo(idle);
		assertSame(Activity.IDLE, patched.activityType());

		int pickup = -1;
		int transport = -1;
		int index = 0;
		for (Pair<Integer, ? extends BehaviorControl<? super CopperGolem>> pair : patched.behaviorPriorityPairs()) {
			if (pair.getSecond() instanceof PickUpFromWolf) {
				pickup = pair.getFirst();
			} else if (pair.getSecond() instanceof TransportItemsBetweenContainers) {
				transport = pair.getFirst();
			}
			index++;
		}
		assertEquals(idle.behaviorPriorityPairs().size() + 1, index, "the vanilla behaviors stay");
		assertTrue(pickup < transport, "the pickup runs before the transport");

		// The brain accepts the activity and registers the memories of the new behavior.
		Brain<CopperGolem> brain = new Brain<>(List.of(), List.of(), List.of(patched), MemoryMap.EMPTY, RandomSource.create()) {
		};
		brain.setActiveActivityToFirstValid(ImmutableList.of(Activity.IDLE));
		assertTrue(brain.isActive(Activity.IDLE));
		assertInstanceOf(PickUpFromWolf.class, patched.behaviorPriorityPairs().get(0).getSecond());
	}
}
