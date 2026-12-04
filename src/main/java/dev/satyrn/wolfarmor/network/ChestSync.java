// Sends the chest flag of a wolf to the players that have the mod. A player gets it when the player starts to track the
// wolf and again when the flag changes.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class ChestSync {
	private ChestSync() {
	}

	public static void send(ServerPlayer player, Wolf wolf) {
		if (ClientSupport.hasMod(player)) {
			ServerPlayNetworking.send(player, new WolfChestPayload(wolf.getId(), WolfStorage.of(wolf).chest));
		}
	}

	public static void broadcast(Wolf wolf) {
		WolfChestPayload payload = new WolfChestPayload(wolf.getId(), WolfStorage.of(wolf).chest);
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
