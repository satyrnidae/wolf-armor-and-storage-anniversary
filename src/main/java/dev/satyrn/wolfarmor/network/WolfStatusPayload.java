// Optional payload. It gives a client with the mod the values of a tamed wolf that the client cannot read. Those are
// the food level, the saturation, the absorption and the effects that change the status icons. The client draws the
// stats under the name tag of the wolf with them. A client without the mod never gets it.
package dev.satyrn.wolfarmor.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * @param food       the food level, 0 to 20, or -1 if the wolf has no hunger
 * @param saturation the saturation in tenths
 * @param absorption the absorption in health points, rounded up
 * @param effects    the flags of WolfStatus
 */
public record WolfStatusPayload(int wolfId, int food, int saturation, int absorption, int effects)
	implements CustomPacketPayload {
	public static final Type<WolfStatusPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_status"));

	public static final StreamCodec<RegistryFriendlyByteBuf, WolfStatusPayload> CODEC =
		StreamCodec.of(WolfStatusPayload::write, WolfStatusPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, WolfStatusPayload payload) {
		buf.writeVarInt(payload.wolfId);
		// The food level and the saturation are small. A shift of 1 keeps -1 as 0.
		buf.writeVarInt(payload.food + 1);
		buf.writeVarInt(payload.saturation);
		buf.writeVarInt(payload.absorption);
		buf.writeVarInt(payload.effects);
	}

	private static WolfStatusPayload read(RegistryFriendlyByteBuf buf) {
		return new WolfStatusPayload(buf.readVarInt(), buf.readVarInt() - 1, buf.readVarInt(), buf.readVarInt(),
			buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
