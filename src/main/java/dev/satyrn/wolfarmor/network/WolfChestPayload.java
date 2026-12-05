// Optional payload. It tells a client with the mod whether a wolf has a chest, so the client draws it.
// The items stay on the server. A client without the mod never gets it.
package dev.satyrn.wolfarmor.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record WolfChestPayload(int wolfId, boolean chest, int kind) implements CustomPacketPayload {
	public static final Type<WolfChestPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_chest"));

	public static final StreamCodec<RegistryFriendlyByteBuf, WolfChestPayload> CODEC =
		StreamCodec.of(WolfChestPayload::write, WolfChestPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, WolfChestPayload payload) {
		buf.writeVarInt(payload.wolfId);
		buf.writeBoolean(payload.chest);
		buf.writeVarInt(payload.kind);
	}

	private static WolfChestPayload read(RegistryFriendlyByteBuf buf) {
		return new WolfChestPayload(buf.readVarInt(), buf.readBoolean(), buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
