// Opens the chest of a wolf for a player. A player without the mod gets the plain chest menu, generic_9x3, or
// generic_9x6 for an ender or a copper chest. The wolf name is the title. The code creates the menu for each player,
// so a player with the mod can get a custom menu.
package dev.satyrn.wolfarmor.world.inventory;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.ClientSupport;
import dev.satyrn.wolfarmor.network.EffectsPayload;
import dev.satyrn.wolfarmor.network.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Targeting;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.GearContainer;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.Hunger;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;

public final class ChestOpener {
	private ChestOpener() {
	}

	public static void open(ServerPlayer player, Wolf wolf) {
		ChestVariant chestVariant = ChestVariant.of(WolfHooks.of(wolf));
		boolean custom = ClientSupport.hasMod(player);
		player.openMenu(new SimpleMenuProvider((containerId, playerInventory, ignored) -> {
			if (!custom) {
				return chestVariant.hasLargeMenu() ? new PlainEnderMenu(containerId, playerInventory, wolf,
					storage(wolf, player, chestVariant))
					: new PlainWolfMenu(containerId, playerInventory, wolf);
			}
			// The payload goes first on the same connection. The client uses it to replace the plain chest screen.
			ServerPlayNetworking.send(player, new OpenWolfGuiPayload(containerId, wolf.getId(),
				WolfConfig.hunger && wolf.isTame() ? WolfHooks.of(wolf).hunger.level() : -1,
				Mth.ceil(wolf.getAbsorptionAmount()), chestVariant.code()));
			Runnable effects = () -> ServerPlayNetworking.send(player,
				new EffectsPayload(wolf.getId(), List.copyOf(wolf.getActiveEffects())));
			if (chestVariant.hasLargeMenu()) {
				WolfEnderMenu menu = new WolfEnderMenu(MenuType.GENERIC_9x6, containerId, playerInventory,
					storage(wolf, player, chestVariant), new GearContainer(wolf), stats(wolf));
				menu.setEffectSync(effects);
				return menu;
			}
			WolfMenu menu = new WolfMenu(MenuType.GENERIC_9x1, containerId, playerInventory,
				WolfHooks.of(wolf).inventory(), new GearContainer(wolf), () -> WolfHooks.of(wolf).hasChest(), stats(wolf));
			menu.setEffectSync(effects);
			return menu;
		}, title(wolf)));
	}

	/** The 27 slots of the large menu. A copper chest is the inventory of the wolf. An ender chest is the owner view. */
	private static Container storage(Wolf wolf, ServerPlayer player, ChestVariant chestVariant) {
		return chestVariant == ChestVariant.COPPER ? WolfHooks.of(wolf).inventory() : EnderView.of(wolf, player);
	}

	/** The wolf name, then the personality in brackets, as "Name [Personality]". An unnamed wolf shows as Wolf. */
	static Component title(Wolf wolf) {
		MutableComponent name = wolf.getDisplayName().copy();
		return Targeting.applies(wolf)
			? name.append(" [").append(Component.translatableWithFallback(WolfHooks.of(wolf).personality.translationKey(),
				WolfHooks.of(wolf).personality.label())).append("]")
			: name;
	}

	/** The stats that the server syncs to the screen of a client with the mod. */
	private static ContainerData stats(Wolf wolf) {
		return new ContainerData() {
			@Override
			public int get(int index) {
				// Slot 2 is the absorption in half hearts. Vanilla does not sync it for a wolf.
				if (index == 2) {
					return Mth.ceil(wolf.getAbsorptionAmount());
				}
				if (!WolfConfig.hunger || !wolf.isTame()) {
					return -1;
				}
				Hunger hunger = WolfHooks.of(wolf).hunger;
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
		};
	}
}
