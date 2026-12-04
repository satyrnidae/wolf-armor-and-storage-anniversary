// Optional payload. It gives a client with the mod the items that a wolf shows on its body. Those are a bow on the
// back, 2 tools on the sides and a charm at the collar. The items come from all slots of the wolf, and the chest stays
// on the server.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfDisplay;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record WolfDisplayPayload(int wolfId, WolfDisplay display) implements CustomPacketPayload {
	public static final Type<WolfDisplayPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_display"));

	public static final StreamCodec<RegistryFriendlyByteBuf, WolfDisplayPayload> CODEC =
		StreamCodec.of(WolfDisplayPayload::write, WolfDisplayPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, WolfDisplayPayload payload) {
		buf.writeVarInt(payload.wolfId);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.slung());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.side1());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.side2());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.charm());
	}

	private static WolfDisplayPayload read(RegistryFriendlyByteBuf buf) {
		int wolfId = buf.readVarInt();
		ItemStack slung = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack side1 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack side2 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack charm = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		return new WolfDisplayPayload(wolfId, new WolfDisplay(slung, side1, side2, charm));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
