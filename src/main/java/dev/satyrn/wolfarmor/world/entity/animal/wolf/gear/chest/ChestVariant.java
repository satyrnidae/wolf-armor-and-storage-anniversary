// The variant of chest that a wolf carries. The variant comes from the item that attached the chest, so no new data
// is saved. An empty chest item belongs to a chest of an old save, which is a plain chest.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum ChestVariant {
	PLAIN,
	ENDER,
	COPPER;

	/** The payload code of the variant. The open and the chest payloads send it as a varint. */
	public int code() {
		return this.ordinal();
	}

	/** The variant for a payload code. An unknown code is a plain chest. */
	public static ChestVariant fromCode(int code) {
		return switch (code) {
			case 1 -> ENDER;
			case 2 -> COPPER;
			default -> PLAIN;
		};
	}

	public static ChestVariant of(Item chestItem) {
		if (chestItem == Items.ENDER_CHEST) {
			return ENDER;
		}
		return CopperWeatheringStage.of(chestItem) != null ? COPPER : PLAIN;
	}

	public static ChestVariant of(ItemStack chestItem) {
		return of(chestItem.getItem());
	}

	public static ChestVariant of(WolfData data) {
		return of(data.chestItem());
	}
}
