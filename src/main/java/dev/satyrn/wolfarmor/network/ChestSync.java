// Sends the chest flag of a wolf to the players that have the mod. A player gets it when the player starts to track the
// wolf and again when the flag changes.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class ChestSync {
	private ChestSync() {
	}

	private static ChestPayload payload(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		return new ChestPayload(wolf.getId(), data.hasChest(), ChestVariant.of(data).code(), ChestTextureLookup.weathering(data));
	}

	public static void send(ServerPlayer player, Wolf wolf) {
		if (ClientSupport.hasMod(player)) {
			ServerPlayNetworking.send(player, payload(wolf));
		}
	}

	public static void broadcast(Wolf wolf) {
		ChestPayload payload = payload(wolf);
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
