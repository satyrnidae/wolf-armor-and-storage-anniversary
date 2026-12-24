// Sends the display items of a wolf to the players that have the mod. A player gets them when the player starts to
// track the wolf, and all tracking players get them again when the items change. The check runs twice each second.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class DisplaySync {
	private DisplaySync() {
	}

	public static void send(ServerPlayer player, Wolf wolf) {
		if (ClientSupport.hasMod(player) && ClientSupport.hasDisplay(player)) {
			ServerPlayNetworking.send(player, new DisplayPayload(wolf.getId(), DisplayItems.of(wolf)));
		}
	}

	/** Runs once each tick on a server. It sends the items to the tracking players if they changed. */
	public static void tick(Wolf wolf) {
		if (wolf.tickCount % 10 != 0) {
			return;
		}
		refresh(wolf);
	}

	/** Sends the items to the tracking players now if they changed. */
	public static void refresh(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		DisplayItems now = DisplayItems.of(wolf);
		if (data.sentDisplay != null && data.sentDisplay.sameAs(now)) {
			return;
		}
		data.sentDisplay = now;
		DisplayPayload payload = new DisplayPayload(wolf.getId(), now);
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player) && ClientSupport.hasDisplay(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
