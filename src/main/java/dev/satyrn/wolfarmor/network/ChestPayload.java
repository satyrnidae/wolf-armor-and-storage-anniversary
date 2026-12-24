// Optional payload. It tells a client with the mod whether a wolf has a chest, so the client draws it.
// The items stay on the server. A client without the mod never gets it.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChestPayload(int wolfId, boolean chest, int chestVariant,
	CopperWeatheringStage weathering) implements CustomPacketPayload {
	public static final Type<ChestPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_chest_2"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ChestPayload> CODEC =
		StreamCodec.of(ChestPayload::write, ChestPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, ChestPayload payload) {
		buf.writeVarInt(payload.wolfId);
		buf.writeBoolean(payload.chest);
		buf.writeVarInt(payload.chestVariant);
		buf.writeVarInt(payload.weathering.code());
	}

	private static ChestPayload read(RegistryFriendlyByteBuf buf) {
		return new ChestPayload(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), CopperWeatheringStage.fromCode(buf.readVarInt()));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
