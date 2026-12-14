// Sends the display items of a wolf to the players that have the mod. A player gets them when the player starts to
// track the wolf, and all tracking players get them again when the items change. The check runs twice each second.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfDisplay;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class DisplaySync {
	private DisplaySync() {
	}

	public static void send(ServerPlayer player, Wolf wolf) {
		if (ClientSupport.hasMod(player)) {
			ServerPlayNetworking.send(player, new WolfDisplayPayload(wolf.getId(), WolfDisplay.of(wolf)));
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
		WolfData data = WolfStorage.of(wolf);
		WolfDisplay now = WolfDisplay.of(wolf);
		if (data.sentDisplay != null && data.sentDisplay.sameAs(now)) {
			return;
		}
		data.sentDisplay = now;
		WolfDisplayPayload payload = new WolfDisplayPayload(wolf.getId(), now);
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
