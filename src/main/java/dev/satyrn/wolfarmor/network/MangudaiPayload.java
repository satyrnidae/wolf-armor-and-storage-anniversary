// Optional payload. It gives a client with the mod the pose of the Mangudai rider of a wolf. The pose has the kind of
// weapon, the phase of the cycle and the start of the phase. It also has the weapon itself, because the chest stays on
// the server. The client plays the animation from the game time. The kind NONE means no rider.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record MangudaiPayload(int wolfId, MangudaiKind kind, MangudaiState.Phase phase, long phaseStart, int phaseLength,
	ItemStack held, float lookYaw, float lookPitch) implements CustomPacketPayload {
	public static final Type<MangudaiPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "mangudai"));

	public static final StreamCodec<RegistryFriendlyByteBuf, MangudaiPayload> CODEC =
		StreamCodec.of(MangudaiPayload::write, MangudaiPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, MangudaiPayload payload) {
		buf.writeVarInt(payload.wolfId);
		buf.writeVarInt(payload.kind.ordinal());
		buf.writeVarInt(payload.phase.ordinal());
		buf.writeVarLong(payload.phaseStart);
		buf.writeVarInt(payload.phaseLength);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.held);
		buf.writeFloat(payload.lookYaw);
		buf.writeFloat(payload.lookPitch);
	}

	private static MangudaiPayload read(RegistryFriendlyByteBuf buf) {
		int wolfId = buf.readVarInt();
		MangudaiKind kind = MangudaiKind.byId(buf.readVarInt());
		MangudaiState.Phase phase = MangudaiState.Phase.byId(buf.readVarInt());
		long start = buf.readVarLong();
		int length = buf.readVarInt();
		ItemStack held = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		float lookYaw = buf.readFloat();
		float lookPitch = buf.readFloat();
		return new MangudaiPayload(wolfId, kind, phase, start, length, held, lookYaw, lookPitch);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
