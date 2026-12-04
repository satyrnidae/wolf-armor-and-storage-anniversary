// Tells whether a player has the mod. The server uses this to pick between the vanilla and the custom path.
package dev.satyrn.wolfarmor.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ClientSupport {
	private ClientSupport() {
	}

	/** True if the player can receive the payloads of this mod. */
	public static boolean hasMod(ServerPlayer player) {
		return ServerPlayNetworking.canSend(player, OpenWolfGuiPayload.TYPE);
	}
}
