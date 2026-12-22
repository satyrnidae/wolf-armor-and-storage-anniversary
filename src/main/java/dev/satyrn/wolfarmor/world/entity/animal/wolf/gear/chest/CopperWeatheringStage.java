// The weathering step of a copper chest item. The step comes from the item, so nothing new is saved. A waxed item has
// the step of its unwaxed item.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.WeatheringCopperCollection;

public enum CopperWeatheringStage {
	UNAFFECTED,
	EXPOSED,
	WEATHERED,
	OXIDIZED;

	/** The step of a copper chest item or a waxed copper chest item. Null for any other item. */
	public static CopperWeatheringStage of(Item item) {
		WeatheringCopperCollection<Item> chests = Items.COPPER_CHEST;
		CopperWeatheringStage stage = of(item, chests.weathering());
		return stage != null ? stage : of(item, chests.waxed());
	}

	private static CopperWeatheringStage of(Item item, WeatheringCopperCollection.ByState<Item> group) {
		if (item == group.unaffected()) {
			return UNAFFECTED;
		} else if (item == group.exposed()) {
			return EXPOSED;
		} else if (item == group.weathered()) {
			return WEATHERED;
		} else if (item == group.oxidized()) {
			return OXIDIZED;
		}
		return null;
	}
}
