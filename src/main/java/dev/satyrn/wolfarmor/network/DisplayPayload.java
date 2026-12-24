// Optional payload. It gives a client with the mod the items that a wolf shows on its body. Those are a bow on the
// back, 2 tools on the sides and a charm at the collar, and the state of the quiver. The items come from all slots of
// the wolf, and the chest stays on the server.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record DisplayPayload(int wolfId, DisplayItems display) implements CustomPacketPayload {
	public static final Type<DisplayPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_display_v3"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DisplayPayload> CODEC =
		StreamCodec.of(DisplayPayload::write, DisplayPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, DisplayPayload payload) {
		buf.writeVarInt(payload.wolfId);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.slung());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.side1());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.side2());
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.charm());
		// The state is -1 or more. It goes over the wire as 0 or more.
		buf.writeVarInt(payload.display.quiver() + 1);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.display.ammo());
	}

	private static DisplayPayload read(RegistryFriendlyByteBuf buf) {
		int wolfId = buf.readVarInt();
		ItemStack slung = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack side1 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack side2 = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack charm = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		int quiver = Math.max(DisplayItems.QUIVER_HIDDEN, Math.min(QuiverParts.ARROWS.size(), buf.readVarInt() - 1));
		ItemStack ammo = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		return new DisplayPayload(wolfId, new DisplayItems(slung, side1, side2, charm, quiver, ammo));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
