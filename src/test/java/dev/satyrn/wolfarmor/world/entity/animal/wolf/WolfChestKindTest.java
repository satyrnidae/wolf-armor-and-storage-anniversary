// Checks that the chest item decides the chest kind.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.WeatheringCopperCollection;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WolfChestKindTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void emptyItemIsPlain() {
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(ItemStack.EMPTY));
	}

	@Test
	void chestAndTrappedChestArePlain() {
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(Items.CHEST));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(Items.TRAPPED_CHEST));
	}

	@Test
	void enderChestIsEnder() {
		assertEquals(WolfChestKind.ENDER, WolfChestKind.of(Items.ENDER_CHEST));
	}

	@Test
	void codeRoundTrips() {
		assertEquals(WolfChestKind.ENDER, WolfChestKind.fromCode(WolfChestKind.ENDER.code()));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.fromCode(WolfChestKind.PLAIN.code()));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.fromCode(9));
	}

	private static Item[] copper() {
		return steps(Items.COPPER_CHEST.weathering());
	}

	private static Item[] waxed() {
		return steps(Items.COPPER_CHEST.waxed());
	}

	private static Item[] steps(WeatheringCopperCollection.ByState<Item> state) {
		return new Item[] {state.unaffected(), state.exposed(), state.weathered(), state.oxidized()};
	}

	@Test
	void allEightCopperItemsAreCopper() {
		for (Item item : copper()) {
			assertEquals(WolfChestKind.COPPER, WolfChestKind.of(item));
		}
		for (Item item : waxed()) {
			assertEquals(WolfChestKind.COPPER, WolfChestKind.of(item));
		}
	}

	@Test
	void copperCodeIsTwoAndRoundTrips() {
		assertEquals(2, WolfChestKind.COPPER.code());
		assertEquals(WolfChestKind.COPPER, WolfChestKind.fromCode(2));
	}

	@Test
	void stepOfWaxedItemIsStepOfUnwaxedItem() {
		CopperWeatheringStage[] steps = CopperWeatheringStage.values();
		assertEquals(4, steps.length);
		for (int i = 0; i < 4; i++) {
			assertEquals(steps[i], CopperWeatheringStage.of(copper()[i]));
			assertEquals(steps[i], CopperWeatheringStage.of(waxed()[i]));
			assertEquals(i, steps[i].ordinal());
		}
		assertEquals(CopperWeatheringStage.UNAFFECTED, steps[0]);
		assertEquals(CopperWeatheringStage.OXIDIZED, steps[3]);
	}

	@Test
	void stepOfOtherItemsIsNull() {
		assertNull(CopperWeatheringStage.of(Items.CHEST));
		assertNull(CopperWeatheringStage.of(Items.ENDER_CHEST));
		assertNull(CopperWeatheringStage.of(ItemStack.EMPTY.getItem()));
	}
}
