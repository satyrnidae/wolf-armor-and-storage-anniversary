// Checks that the chest item decides the chest variant.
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

class ChestVariantTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void emptyItemIsPlain() {
		assertEquals(ChestVariant.PLAIN, ChestVariant.of(ItemStack.EMPTY));
	}

	@Test
	void chestAndTrappedChestArePlain() {
		assertEquals(ChestVariant.PLAIN, ChestVariant.of(Items.CHEST));
		assertEquals(ChestVariant.PLAIN, ChestVariant.of(Items.TRAPPED_CHEST));
	}

	@Test
	void enderChestIsEnder() {
		assertEquals(ChestVariant.ENDER, ChestVariant.of(Items.ENDER_CHEST));
	}

	@Test
	void codeRoundTrips() {
		assertEquals(ChestVariant.ENDER, ChestVariant.fromCode(ChestVariant.ENDER.code()));
		assertEquals(ChestVariant.PLAIN, ChestVariant.fromCode(ChestVariant.PLAIN.code()));
		assertEquals(ChestVariant.PLAIN, ChestVariant.fromCode(9));
	}

	private static Item[] copper() {
		return stages(Items.COPPER_CHEST.weathering());
	}

	private static Item[] waxed() {
		return stages(Items.COPPER_CHEST.waxed());
	}

	private static Item[] stages(WeatheringCopperCollection.ByState<Item> state) {
		return new Item[] {state.unaffected(), state.exposed(), state.weathered(), state.oxidized()};
	}

	@Test
	void allEightCopperItemsAreCopper() {
		for (Item item : copper()) {
			assertEquals(ChestVariant.COPPER, ChestVariant.of(item));
		}
		for (Item item : waxed()) {
			assertEquals(ChestVariant.COPPER, ChestVariant.of(item));
		}
	}

	@Test
	void copperCodeIsTwoAndRoundTrips() {
		assertEquals(2, ChestVariant.COPPER.code());
		assertEquals(ChestVariant.COPPER, ChestVariant.fromCode(2));
	}

	@Test
	void stageOfWaxedItemIsStageOfUnwaxedItem() {
		CopperWeatheringStage[] stages = CopperWeatheringStage.values();
		assertEquals(4, stages.length);
		for (int i = 0; i < 4; i++) {
			assertEquals(stages[i], CopperWeatheringStage.of(copper()[i]));
			assertEquals(stages[i], CopperWeatheringStage.of(waxed()[i]));
			assertEquals(i, stages[i].ordinal());
		}
		assertEquals(CopperWeatheringStage.UNAFFECTED, stages[0]);
		assertEquals(CopperWeatheringStage.OXIDIZED, stages[3]);
	}

	@Test
	void enderAndCopperUseTheLargeMenu() {
		assertEquals(false, ChestVariant.PLAIN.hasLargeMenu());
		assertEquals(true, ChestVariant.ENDER.hasLargeMenu());
		assertEquals(true, ChestVariant.COPPER.hasLargeMenu());
	}

	@Test
	void indicatorShowsTheCopperChestOfTheStep() {
		for (int i = 0; i < 4; i++) {
			assertEquals(copper()[i], ChestVariant.indicator(copper()[i]));
			assertEquals(copper()[i], ChestVariant.indicator(waxed()[i]));
		}
	}

	@Test
	void indicatorShowsTheEnderAndPlainChests() {
		assertEquals(Items.ENDER_CHEST, ChestVariant.indicator(Items.ENDER_CHEST));
		assertEquals(Items.CHEST, ChestVariant.indicator(Items.TRAPPED_CHEST));
		assertEquals(Items.CHEST, ChestVariant.indicator(ItemStack.EMPTY.getItem()));
	}

	@Test
	void stageOfOtherItemsIsNull() {
		assertNull(CopperWeatheringStage.of(Items.CHEST));
		assertNull(CopperWeatheringStage.of(Items.ENDER_CHEST));
		assertNull(CopperWeatheringStage.of(ItemStack.EMPTY.getItem()));
	}
}
