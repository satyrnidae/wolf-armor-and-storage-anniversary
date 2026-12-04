// Sends the status payload of a tamed wolf to the players with the mod. A player gets it when the player starts to
// track the wolf, and again when a value changes.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class StatusSync {
	private StatusSync() {
	}

	/** The payload for the wolf now. */
	static WolfStatusPayload payload(Wolf wolf) {
		boolean hunger = WolfConfig.hunger;
		return new WolfStatusPayload(wolf.getId(), hunger ? WolfStorage.of(wolf).hunger.level() : -1,
			hunger ? Math.round(WolfStorage.of(wolf).hunger.saturation() * 10.0F) : 0,
			Mth.ceil(wolf.getAbsorptionAmount()), NameRewrite.effectFlags(wolf));
	}

	/** Runs once per tick for each wolf on a server. It sends to the tracking players if a value changed. */
	public static void tick(Wolf wolf) {
		if (!wolf.isTame()) {
			return;
		}
		WolfData data = WolfStorage.of(wolf);
		WolfStatusPayload now = payload(wolf);
		if (now.equals(data.sentStatus)) {
			return;
		}
		data.sentStatus = now;
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player)) {
				ServerPlayNetworking.send(player, now);
			}
		}
	}

	/** Sends the status to a player that starts to track the wolf. */
	public static void send(ServerPlayer player, Wolf wolf) {
		if (wolf.isTame() && ClientSupport.hasMod(player)) {
			ServerPlayNetworking.send(player, payload(wolf));
		}
	}
}
