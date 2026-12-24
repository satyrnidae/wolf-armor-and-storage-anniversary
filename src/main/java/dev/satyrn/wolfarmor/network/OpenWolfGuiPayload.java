// Optional payload. The server sends it before it opens the chest menu of a wolf, to a client that has the mod.
// The client then opens the custom screen in place of the plain chest screen. A client without the mod never gets it.
// The id has a version suffix. A client with an old version of the mod cannot read the variant field.
// ClientSupport.hasMod uses this type, so the server treats such a client as a client without the mod. That client gets
// the plain menu and the display entities. It gets no chest, display, status or Mangudai payload.
package dev.satyrn.wolfarmor.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record OpenWolfGuiPayload(int containerId, int wolfId, int foodLevel, int absorption,
	int chestVariant) implements CustomPacketPayload {
	public static final Type<OpenWolfGuiPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "open_gui_3"));

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenWolfGuiPayload> CODEC =
		StreamCodec.of(OpenWolfGuiPayload::write, OpenWolfGuiPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, OpenWolfGuiPayload payload) {
		buf.writeVarInt(payload.containerId);
		buf.writeVarInt(payload.wolfId);
		// The first stats, so the screen has its final size at once. The food level is -1 without hunger.
		buf.writeVarInt(payload.foodLevel + 1);
		buf.writeVarInt(payload.absorption);
		// The chest variant. The code of ChestVariant: 0 plain, 1 ender, 2 copper.
		buf.writeVarInt(payload.chestVariant);
	}

	private static OpenWolfGuiPayload read(RegistryFriendlyByteBuf buf) {
		return new OpenWolfGuiPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1, buf.readVarInt(),
			buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
