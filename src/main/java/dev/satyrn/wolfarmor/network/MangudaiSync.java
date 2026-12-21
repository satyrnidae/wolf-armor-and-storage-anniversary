// Sends the pose of the Mangudai rider of a wolf to the players that have the mod. A player gets it when the player
// starts to track the wolf. All tracking players get it again when the kind, the phase or the start of the phase
// changes.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public final class MangudaiSync {
	/** The server sends the look again when it turns by this many degrees. */
	private static final float LOOK_STEP = 3.0F;

	private MangudaiSync() {
	}

	private static MangudaiPayload payload(Wolf wolf, WolfData data) {
		MangudaiState state = data.mangudai;
		ItemStack held = Mangudai.held(wolf, data).copyWithCount(1);
		return new MangudaiPayload(wolf.getId(), state.kind, state.phase, state.phaseStart, state.phaseLength, held,
			state.lookYaw, state.lookPitch);
	}

	/** A player starts to track the wolf. */
	public static void send(ServerPlayer player, Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		if (data.mangudai.present() && ClientSupport.hasMod(player)) {
			ServerPlayNetworking.send(player, payload(wolf, data));
		}
	}

	/** Sends the pose to the tracking players if it changed since the last send. */
	public static void tick(Wolf wolf, WolfData data) {
		MangudaiState state = data.mangudai;
		boolean looked = Math.abs(Mth.wrapDegrees(state.lookYaw - state.sentLookYaw)) >= LOOK_STEP
			|| Math.abs(state.lookPitch - state.sentLookPitch) >= LOOK_STEP;
		if (state.kind == state.sentKind && state.phase == state.sentPhase && state.phaseStart == state.sentStart && !looked) {
			return;
		}
		state.sentLookYaw = state.lookYaw;
		state.sentLookPitch = state.lookPitch;
		state.sentKind = state.kind;
		state.sentPhase = state.phase;
		state.sentStart = state.phaseStart;
		MangudaiPayload payload = payload(wolf, data);
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (ClientSupport.hasMod(player)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
