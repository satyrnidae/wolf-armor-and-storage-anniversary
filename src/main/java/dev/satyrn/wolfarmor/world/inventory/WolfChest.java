// Opens the chest of a wolf for a player. A player without the mod gets the plain chest menu generic_9x3. The wolf name
// is the title. The code creates the menu for each player, so a player with the mod can get a custom menu.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.ClientSupport;
import dev.satyrn.wolfarmor.network.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.network.WolfEffectsPayload;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGearContainer;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHunger;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfInventory;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfTargeting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;

public final class WolfChest {
	private WolfChest() {
	}

	public static void open(ServerPlayer player, Wolf wolf) {
		WolfInventory inventory = WolfStorage.of(wolf).inventory;
		boolean custom = ClientSupport.hasMod(player);
		player.openMenu(new SimpleMenuProvider((containerId, playerInventory, ignored) -> {
			if (!custom) {
				return new PlainWolfMenu(containerId, playerInventory, wolf);
			}
			// The payload goes first on the same connection. The client uses it to replace the plain chest screen.
			ServerPlayNetworking.send(player, new OpenWolfGuiPayload(containerId, wolf.getId(),
				WolfConfig.hunger && wolf.isTame() ? WolfStorage.of(wolf).hunger.level() : -1,
				Mth.ceil(wolf.getAbsorptionAmount())));
			WolfMenu menu = new WolfMenu(MenuType.GENERIC_9x1, containerId, playerInventory, inventory,
				new WolfGearContainer(wolf), () -> WolfStorage.of(wolf).chest, new ContainerData() {
				@Override
				public int get(int index) {
					// Slot 2 is the absorption in half hearts. Vanilla does not sync it for a wolf.
					if (index == 2) {
						return Mth.ceil(wolf.getAbsorptionAmount());
					}
					if (!WolfConfig.hunger || !wolf.isTame()) {
						return -1;
					}
					WolfHunger hunger = WolfStorage.of(wolf).hunger;
					// Slot 0 is the food level. Slot 1 is the saturation in tenths, for the bounce of the food bar.
					return index == 0 ? hunger.level() : Math.round(hunger.saturation() * 10.0F);
				}

				@Override
				public void set(int index, int value) {
				}

				@Override
				public int getCount() {
					return 3;
				}
			});
				menu.setEffectSync(() -> ServerPlayNetworking.send(player,
					new WolfEffectsPayload(wolf.getId(), List.copyOf(wolf.getActiveEffects()))));
				return menu;
		}, title(wolf)));
	}

	/** The wolf name, then the personality in brackets, as "Name [Personality]". An unnamed wolf shows as Wolf. */
	static Component title(Wolf wolf) {
		MutableComponent name = wolf.getDisplayName().copy();
		return WolfTargeting.applies(wolf)
			? name.append(" [" + WolfStorage.of(wolf).personality.label() + "]")
			: name;
	}
}
