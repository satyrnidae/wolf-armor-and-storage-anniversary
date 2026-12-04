// Sent by a client with the mod when the player presses the remove chest button of the wolf screen.
// The server checks that the player has the menu of that wolf open before it removes the chest.
package dev.satyrn.wolfarmor.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RemoveChestPayload(int wolfId) implements CustomPacketPayload {
	public static final Type<RemoveChestPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "remove_chest"));

	public static final StreamCodec<RegistryFriendlyByteBuf, RemoveChestPayload> CODEC =
		StreamCodec.of((buf, payload) -> buf.writeVarInt(payload.wolfId), buf -> new RemoveChestPayload(buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
