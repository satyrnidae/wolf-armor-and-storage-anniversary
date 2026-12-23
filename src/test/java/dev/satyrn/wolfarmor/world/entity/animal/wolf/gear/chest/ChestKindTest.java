// Checks that the chest item decides the chest kind.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.WeatheringCopperCollection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ChestKindTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void emptyItemIsPlain() {
		assertEquals(ChestKind.PLAIN, ChestKind.of(ItemStack.EMPTY));
	}

	@Test
	void chestAndTrappedChestArePlain() {
		assertEquals(ChestKind.PLAIN, ChestKind.of(Items.CHEST));
		assertEquals(ChestKind.PLAIN, ChestKind.of(Items.TRAPPED_CHEST));
	}

	@Test
	void enderChestIsEnder() {
		assertEquals(ChestKind.ENDER, ChestKind.of(Items.ENDER_CHEST));
	}

	@Test
	void codeRoundTrips() {
		assertEquals(ChestKind.ENDER, ChestKind.fromCode(ChestKind.ENDER.code()));
		assertEquals(ChestKind.PLAIN, ChestKind.fromCode(ChestKind.PLAIN.code()));
		assertEquals(ChestKind.PLAIN, ChestKind.fromCode(9));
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
			assertEquals(ChestKind.COPPER, ChestKind.of(item));
		}
		for (Item item : waxed()) {
			assertEquals(ChestKind.COPPER, ChestKind.of(item));
		}
	}

	@Test
	void copperCodeIsTwoAndRoundTrips() {
		assertEquals(2, ChestKind.COPPER.code());
		assertEquals(ChestKind.COPPER, ChestKind.fromCode(2));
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

	@Test
	void enderAndCopperUseTheLargeMenu() {
		assertEquals(false, ChestKind.PLAIN.hasLargeMenu());
		assertEquals(true, ChestKind.ENDER.hasLargeMenu());
		assertEquals(true, ChestKind.COPPER.hasLargeMenu());
	}

	@Test
	void indicatorShowsTheCopperChestOfTheStep() {
		Item[] unwaxed = {Items.COPPER_CHEST.weathering().unaffected(), Items.COPPER_CHEST.weathering().exposed(),
			Items.COPPER_CHEST.weathering().weathered(), Items.COPPER_CHEST.weathering().oxidized()};
		Item[] waxed = {Items.COPPER_CHEST.waxed().unaffected(), Items.COPPER_CHEST.waxed().exposed(),
			Items.COPPER_CHEST.waxed().weathered(), Items.COPPER_CHEST.waxed().oxidized()};
		for (int i = 0; i < 4; i++) {
			assertEquals(unwaxed[i], ChestKind.indicator(unwaxed[i]));
			assertEquals(unwaxed[i], ChestKind.indicator(waxed[i]));
		}
	}

	@Test
	void indicatorShowsTheEnderAndPlainChests() {
		assertEquals(Items.ENDER_CHEST, ChestKind.indicator(Items.ENDER_CHEST));
		assertEquals(Items.CHEST, ChestKind.indicator(Items.TRAPPED_CHEST));
		assertEquals(Items.CHEST, ChestKind.indicator(ItemStack.EMPTY.getItem()));
	}
}
