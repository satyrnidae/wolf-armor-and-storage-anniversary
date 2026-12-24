// The weathering stage of a copper chest item. The stage comes from the item, so nothing new is saved. A waxed item has
// the stage of its unwaxed item. The code of a stage is its ordinal. The chest payload sends the code as a varint.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.WeatheringCopperCollection;

public enum CopperWeatheringStage {
	UNAFFECTED("copper_chest"),
	EXPOSED("exposed_copper_chest"),
	WEATHERED("weathered_copper_chest"),
	OXIDIZED("oxidized_copper_chest");

	private final String texture;

	CopperWeatheringStage(String texture) {
		this.texture = texture;
	}

	/** The name of the entity texture of the chest at this stage, without the folder and the extension. */
	public String texture() {
		return this.texture;
	}

	/** The payload code of the stage. */
	public int code() {
		return this.ordinal();
	}

	/** The stage for a payload code. A code outside the range gives the nearest stage. */
	public static CopperWeatheringStage fromCode(int code) {
		CopperWeatheringStage[] all = values();
		return all[Math.max(0, Math.min(all.length - 1, code))];
	}

	/** The stage of a copper chest item or a waxed copper chest item. Null for any other item. */
	public static CopperWeatheringStage of(Item item) {
		WeatheringCopperCollection<Item> chests = Items.COPPER_CHEST;
		CopperWeatheringStage stage = of(item, chests.weathering());
		return stage != null ? stage : of(item, chests.waxed());
	}

	/** The unwaxed copper chest item of the step. */
	public Item chestItem() {
		WeatheringCopperCollection.ByState<Item> group = Items.COPPER_CHEST.weathering();
		return switch (this) {
			case UNAFFECTED -> group.unaffected();
			case EXPOSED -> group.exposed();
			case WEATHERED -> group.weathered();
			case OXIDIZED -> group.oxidized();
		};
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
