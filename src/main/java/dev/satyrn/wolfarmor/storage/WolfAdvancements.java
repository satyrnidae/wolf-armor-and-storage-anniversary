// Awards the two advancements of the mod to the owner of a wolf. Both use the impossible trigger, so only this class
// grants them. The check runs once per second for each tamed wolf. It replaces armor_poll of the datapack.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.component.CustomData;

public final class WolfAdvancements {
	private static final int CHECK_INTERVAL = 20;

	private WolfAdvancements() {
	}

	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		if (wolf.tickCount % CHECK_INTERVAL != 0 || !(wolf.getOwner() instanceof ServerPlayer owner)) {
			return;
		}
		if (hasModArmor(wolf)) {
			award(level, owner, "armor_up", "wolf_equipped");
		}
		if (data.chest) {
			award(level, owner, "wolf_pack", "wolf_backpack");
		}
	}

	/** True if the body armor of the wolf is an item of this mod. Its custom data has the wolfarmor_item key. */
	static boolean hasModArmor(Wolf wolf) {
		CustomData custom = wolf.getItemBySlot(EquipmentSlot.BODY).get(DataComponents.CUSTOM_DATA);
		return custom != null && custom.copyTag().contains("wolfarmor_item");
	}

	private static void award(ServerLevel level, ServerPlayer player, String advancement, String criterion) {
		AdvancementHolder holder = level.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("wolfarmor", advancement));
		if (holder != null) {
			player.getAdvancements().award(holder, criterion);
		}
	}
}
