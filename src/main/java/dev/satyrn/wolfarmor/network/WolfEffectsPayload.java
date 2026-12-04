// Optional payload. It gives a client with the mod the active effects of a wolf while the wolf menu is open.
// Vanilla sends the effects of a player only, so the client has no other way to know them.
package dev.satyrn.wolfarmor.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public record WolfEffectsPayload(int wolfId, List<MobEffectInstance> effects) implements CustomPacketPayload {
	public static final Type<WolfEffectsPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath("wolfarmor", "wolf_effects"));

	public static final StreamCodec<RegistryFriendlyByteBuf, WolfEffectsPayload> CODEC =
		StreamCodec.of(WolfEffectsPayload::write, WolfEffectsPayload::read);

	private static final StreamCodec<RegistryFriendlyByteBuf, Holder<MobEffect>> EFFECT =
		ByteBufCodecs.holderRegistry(Registries.MOB_EFFECT);

	private static void write(RegistryFriendlyByteBuf buf, WolfEffectsPayload payload) {
		buf.writeVarInt(payload.wolfId);
		buf.writeVarInt(payload.effects.size());
		for (MobEffectInstance effect : payload.effects) {
			EFFECT.encode(buf, effect.getEffect());
			buf.writeVarInt(effect.getDuration());
			buf.writeVarInt(effect.getAmplifier());
			buf.writeBoolean(effect.isAmbient());
		}
	}

	private static WolfEffectsPayload read(RegistryFriendlyByteBuf buf) {
		int wolfId = buf.readVarInt();
		int count = buf.readVarInt();
		List<MobEffectInstance> effects = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			Holder<MobEffect> effect = EFFECT.decode(buf);
			int duration = buf.readVarInt();
			int amplifier = buf.readVarInt();
			boolean ambient = buf.readBoolean();
			effects.add(new MobEffectInstance(effect, duration, amplifier, ambient, true));
		}
		return new WolfEffectsPayload(wolfId, effects);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
