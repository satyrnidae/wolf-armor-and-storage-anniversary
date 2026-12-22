// The kind of chest that a wolf carries. The kind comes from the item that attached the chest, so no new data is saved.
// An empty chest item belongs to a chest of an old save, which is a plain chest.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum ChestKind {
	PLAIN,
	ENDER,
	COPPER;

	/** The payload code of the kind. The open and the chest payloads send it as a varint. */
	public int code() {
		return this.ordinal();
	}

	/** The kind for a payload code. An unknown code is a plain chest. */
	public static ChestKind fromCode(int code) {
		return switch (code) {
			case 1 -> ENDER;
			case 2 -> COPPER;
			default -> PLAIN;
		};
	}

	public static ChestKind of(Item chestItem) {
		if (chestItem == Items.ENDER_CHEST) {
			return ENDER;
		}
		return CopperWeatheringStage.of(chestItem) != null ? COPPER : PLAIN;
	}

	public static ChestKind of(ItemStack chestItem) {
		return of(chestItem.getItem());
	}

	public static ChestKind of(WolfData data) {
		return of(data.chestItem());
	}
}
