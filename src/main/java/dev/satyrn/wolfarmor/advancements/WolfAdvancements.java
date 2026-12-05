// Awards the two advancements of the mod to the owner of a wolf. Both use the impossible trigger, so only this class
// grants them. An action grants one at once. The wolf gets a mod item in the body armor slot, or the wolf gets a chest.
package dev.satyrn.wolfarmor.advancements;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class WolfAdvancements {
	private WolfAdvancements() {
	}

	/** Call after an item went into a slot of the wolf. Awards armor_up for a mod item in the body armor slot. */
	public static void onEquip(Wolf wolf, EquipmentSlot slot, ItemStack stack) {
		if (slot == EquipmentSlot.BODY && isModArmor(stack)) {
			award(wolf, "armor_up", "wolf_equipped");
		}
	}

	/** Call after the chest attaches to the wolf. Awards wolf_pack. */
	public static void onChest(Wolf wolf) {
		award(wolf, "wolf_pack", "wolf_backpack");
	}

	/** True if the stack is an item of this mod. Its custom data has the wolfarmor_item key. */
	public static boolean isModArmor(ItemStack stack) {
		CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
		return custom != null && custom.copyTag().contains("wolfarmor_item");
	}

	private static void award(Wolf wolf, String advancement, String criterion) {
		if (!(wolf.level() instanceof ServerLevel level) || !(wolf.getOwner() instanceof ServerPlayer player)) {
			return;
		}
		AdvancementHolder holder = level.getServer().getAdvancements()
			.get(Identifier.fromNamespaceAndPath("wolfarmor", advancement));
		if (holder != null) {
			player.getAdvancements().award(holder, criterion);
		}
	}
}
