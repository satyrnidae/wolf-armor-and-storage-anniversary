// Rewrites the name data of wolves in the packets that go to a client without the mod.
// The name data of a carrying wolf is replaced, or added if the packet has none, so the spawn packet is covered too.
package dev.satyrn.wolfarmor.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.mixin.EntityAccessor;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.Identifier;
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
		int nameId = EntityAccessor.wolfarmor$customName().id();
		int visibleId = EntityAccessor.wolfarmor$customNameVisible().id();
		List<DataValue<?>> items = new ArrayList<>(packet.packedItems().size() + 2);
		for (DataValue<?> item : packet.packedItems()) {
			if (item.id() != nameId && item.id() != visibleId) {
				items.add(item);
			}
		}
		items.add(DataValue.create(EntityAccessor.wolfarmor$customName(), name));
		items.add(DataValue.create(EntityAccessor.wolfarmor$customNameVisible(), true));
		return new ClientboundSetEntityDataPacket(packet.id(), items);
	}

	/** The name for a client without the mod, or empty if the wolf carries nothing. */
	public static Optional<Component> composed(Wolf wolf) {
		// With display entities the items and the food show on entities, so the name stays as it is.
		if (WolfConfig.displayEntities) {
			return Optional.empty();
		}
		Component base = wolf.getCustomName() != null ? wolf.getCustomName() : wolf.getType().getDescription();
		return WolfName.compose(base, WolfStorage.of(wolf).chest, weaponId(wolf), offhandId(wolf),
			hungerValue(wolf));
	}

	/** The food level of the wolf in drumsticks. Null if the server has no hunger or the wolf is not tamed. */
	public static Integer hungerValue(Wolf wolf) {
		return WolfConfig.hunger && wolf.isTame() ? WolfStorage.of(wolf).hunger.drumsticks() : null;
	}

	/** The item id of the item in the main hand of the wolf, which is the food while the wolf eats. Null if none. */
	public static Identifier weaponId(Wolf wolf) {
		return itemId(wolf.getMainHandItem());
	}

	/** The item id of the off hand item of the wolf, or WolfName.SHIELD for a blocking item. Null if none. */
	public static Identifier offhandId(Wolf wolf) {
		return itemId(wolf.getOffhandItem());
	}

	/** The item id of a stack, or WolfName.SHIELD for a blocking item. Null if the stack is empty. */
	private static Identifier itemId(ItemStack held) {
		if (held.isEmpty()) {
			return null;
		}
		return held.has(DataComponents.BLOCKS_ATTACKS) ? WolfName.SHIELD : BuiltInRegistries.ITEM.getKey(held.getItem());
	}

	/** Builds a packet with the real name data. The send path rewrites it for a client without the mod. */
	public static ClientboundSetEntityDataPacket nameData(Entity entity) {
		List<DataValue<?>> items = new ArrayList<>();
		items.add(DataValue.create(EntityAccessor.wolfarmor$customName(), Optional.ofNullable(entity.getCustomName())));
		items.add(DataValue.create(EntityAccessor.wolfarmor$customNameVisible(), entity.isCustomNameVisible()));
		return new ClientboundSetEntityDataPacket(entity.getId(), items);
	}
}
