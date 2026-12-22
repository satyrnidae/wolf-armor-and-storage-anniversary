// Rewrites the name data of wolves in the packets that go to a client without the mod. The rewrite replaces the name
// data of a carrying wolf, or adds it if the packet has none, so it covers the spawn packet too.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.services.EntityNameAccess;
import dev.satyrn.wolfarmor.services.WolfArmorServices;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public final class NameRewrite {
	private NameRewrite() {
	}

	/** Returns the packet to send to a client. Returns the same packet if nothing changes. */
	@SuppressWarnings("unchecked")
	public static Packet<?> apply(Packet<?> packet, IntFunction<Entity> entities) {
		if (packet instanceof ClientboundSetEntityDataPacket data) {
			return applyData(data, entities);
		}
		if (packet instanceof ClientboundBundlePacket bundle) {
			List<Packet<? super ClientGamePacketListener>> out = new ArrayList<>();
			boolean changed = false;
			for (Packet<? super ClientGamePacketListener> sub : bundle.subPackets()) {
				Packet<? super ClientGamePacketListener> next =
					(Packet<? super ClientGamePacketListener>) apply(sub, entities);
				changed |= next != sub;
				out.add(next);
			}
			return changed ? new ClientboundBundlePacket(out) : packet;
		}
		return packet;
	}

	private static Packet<?> applyData(ClientboundSetEntityDataPacket packet, IntFunction<Entity> entities) {
		if (!(entities.apply(packet.id()) instanceof Wolf wolf)) {
			return packet;
		}
		Optional<Component> name = composed(wolf);
		if (name.isEmpty()) {
			return packet;
		}
		EntityNameAccess names = WolfArmorServices.entityNames();
		int nameId = names.customName().id();
		int visibleId = names.customNameVisible().id();
		List<DataValue<?>> items = new ArrayList<>(packet.packedItems().size() + 2);
		for (DataValue<?> item : packet.packedItems()) {
			if (item.id() != nameId && item.id() != visibleId) {
				items.add(item);
			}
		}
		items.add(DataValue.create(names.customName(), name));
		items.add(DataValue.create(names.customNameVisible(), wolf.isCustomNameVisible()));
		return new ClientboundSetEntityDataPacket(packet.id(), items);
	}

	/** The name for a client without the mod, or empty if the wolf shows nothing. */
	public static Optional<Component> composed(Wolf wolf) {
		Component base = wolf.getCustomName();
		// With display entities the items show on entities, so the name has the status only.
		boolean items = !WolfConfig.displayEntities;
		return NameBuilder.compose(base, items && WolfHooks.of(wolf).hasChest(), items ? weaponId(wolf) : null,
			items ? offhandId(wolf) : null, statusPart(wolf));
	}

	/** The status part of the name of a wolf, or null if the wolf shows none. */
	public static Component statusPart(Wolf wolf) {
		if (!WolfConfig.statusInNameplate || !wolf.isTame()) {
			return null;
		}
		return NameBuilder.status(wolf.getArmorValue() > 0 ? wolf.getArmorValue() : null, hearts(wolf), hungerValue(wolf),
			StatusRules.kind(effectFlags(wolf)));
	}

	/** The health of the wolf in hearts, or null if the server shows no health. */
	private static Integer hearts(Wolf wolf) {
		return WolfConfig.showHealth ? Mth.ceil(wolf.getHealth() / StatusRules.POINTS_PER_HEART) : null;
	}

	/** The effect flags of the wolf, see StatusRules. */
	public static int effectFlags(Wolf wolf) {
		int flags = 0;
		flags |= wolf.hasEffect(MobEffects.POISON) ? StatusRules.POISON : 0;
		flags |= wolf.hasEffect(MobEffects.WITHER) ? StatusRules.WITHER : 0;
		flags |= wolf.hasEffect(MobEffects.REGENERATION) ? StatusRules.REGENERATION : 0;
		flags |= wolf.hasEffect(MobEffects.HUNGER) ? StatusRules.HUNGER : 0;
		return flags;
	}

	/** The armor and hearts key of the wolf. Two equal keys give the same name. Null if untamed. */
	public static String heartKey(Wolf wolf) {
		if (!WolfConfig.statusInNameplate || !wolf.isTame()) {
			return null;
		}
		return wolf.getArmorValue() + "/" + hearts(wolf) + "/" + StatusRules.kind(effectFlags(wolf)).ordinal();
	}

	/** The food level of the wolf in drumsticks. Null if the server has no hunger or the wolf is not tamed. */
	public static Integer hungerValue(Wolf wolf) {
		return WolfConfig.statusInNameplate && WolfConfig.hunger && wolf.isTame() ? WolfHooks.of(wolf).hunger.drumsticks() : null;
	}

	/** The item id of the item in the main hand of the wolf, which is the food while the wolf eats. Null if none. */
	public static Identifier weaponId(Wolf wolf) {
		return itemId(wolf.getMainHandItem());
	}

	/** The item id of the off hand item of the wolf, or NameBuilder.SHIELD for a blocking item. Null if none. */
	public static Identifier offhandId(Wolf wolf) {
		return itemId(wolf.getOffhandItem());
	}

	/** The item id of a stack, or NameBuilder.SHIELD for a blocking item. Null if the stack is empty. */
	private static Identifier itemId(ItemStack held) {
		if (held.isEmpty()) {
			return null;
		}
		return held.has(DataComponents.BLOCKS_ATTACKS) ? NameBuilder.SHIELD : BuiltInRegistries.ITEM.getKey(held.getItem());
	}

	/** Builds a packet with the real name data. The send path rewrites it for a client without the mod. */
	public static ClientboundSetEntityDataPacket nameData(Entity entity) {
		List<DataValue<?>> items = new ArrayList<>();
		EntityNameAccess names = WolfArmorServices.entityNames();
		items.add(DataValue.create(names.customName(), Optional.ofNullable(entity.getCustomName())));
		items.add(DataValue.create(names.customNameVisible(), entity.isCustomNameVisible()));
		return new ClientboundSetEntityDataPacket(entity.getId(), items);
	}
}
