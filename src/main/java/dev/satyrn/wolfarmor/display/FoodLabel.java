// The food state of a wolf for the players without the mod, on a text display entity above the wolf. A player sees the
// label only while the player looks at the wolf, and for a short time after. The label exists only in packets, as the
// item displays do. The label stays with the rig of the wolf, which tells the label where the wolf is.
package dev.satyrn.wolfarmor.display;

import dev.satyrn.wolfarmor.net.WolfName;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

final class FoodLabel {
	/** The most distance in blocks at which a look at the wolf counts. */
	private static final double RANGE = 8.0D;
	/** The label stays this many ticks after the last look, so it does not blink. */
	private static final long HOLD_TICKS = 20L;
	/** The label sits this far above the top of the wolf, in blocks. The name tag is above it. */
	private static final double HEIGHT = 0.15D;
	private static final int TELEPORT_TICKS = 1;

	private Display.TextDisplay entity;
	private Component text;
	/** The tick at which each player looked at the wolf last. */
	private final Map<UUID, Long> seen = new HashMap<>();
	/** The players that have the label now. */
	private final Set<UUID> shown = new HashSet<>();

	private static boolean looking(ServerPlayer player, Wolf wolf) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
		return wolf.getBoundingBox().inflate(0.25D).clip(eye, end).isPresent();
	}

	private Vec3 place(Wolf wolf, Vec3 base) {
		return base.add(0.0D, wolf.getBbHeight() + HEIGHT, 0.0D);
	}

	/**
	 * Runs once each tick. The food is the food level, 0 to 20, or null if the wolf shows no food. The base is the place
	 * of the wolf that the item displays use.
	 */
	void update(Wolf wolf, ServerLevel level, List<ServerPlayer> targets, Vec3 base, Integer food) {
		Set<UUID> present = new HashSet<>();
		for (ServerPlayer player : targets) {
			present.add(player.getUUID());
		}
		for (UUID id : new ArrayList<>(this.shown)) {
			if (!present.contains(id) || food == null) {
				this.hide(level, id);
			}
		}
		this.seen.keySet().retainAll(present);
		if (food == null) {
			this.text = null;
			return;
		}
		long now = level.getGameTime();
		for (ServerPlayer player : targets) {
			if (looking(player, wolf)) {
				this.seen.put(player.getUUID(), now);
			}
		}
		Component wanted = WolfName.foodBar(food);
		boolean created = this.entity == null;
		if (created) {
			this.entity = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		}
		boolean changed = !created && !wanted.equals(this.text);
		if (created || changed) {
			this.apply(level, wanted);
		}
		this.text = wanted;
		List<Packet<? super ClientGamePacketListener>> follow = new ArrayList<>();
		if (changed) {
			List<SynchedEntityData.DataValue<?>> dirty = this.entity.getEntityData().packDirty();
			if (dirty != null) {
				follow.add(new ClientboundSetEntityDataPacket(this.entity.getId(), dirty));
			}
		}
		Vec3 position = this.place(wolf, base);
		follow.add(ClientboundTeleportEntityPacket.teleport(this.entity.getId(),
			new PositionMoveRotation(position, Vec3.ZERO, 0.0F, 0.0F), Set.of(), false));
		for (ServerPlayer player : targets) {
			UUID id = player.getUUID();
			boolean wants = this.seen.containsKey(id) && now - this.seen.get(id) <= HOLD_TICKS;
			if (wants && this.shown.add(id)) {
				List<Packet<? super ClientGamePacketListener>> spawn = new ArrayList<>();
				spawn.add(new ClientboundAddEntityPacket(this.entity.getId(), this.entity.getUUID(), position.x, position.y,
					position.z, 0.0F, 0.0F, this.entity.getType(), 0, Vec3.ZERO, 0.0D));
				List<SynchedEntityData.DataValue<?>> values = this.entity.getEntityData().getNonDefaultValues();
				if (values != null) {
					spawn.add(new ClientboundSetEntityDataPacket(this.entity.getId(), values));
				}
				player.connection.send(new ClientboundBundlePacket(spawn));
			} else if (!wants && this.shown.contains(id)) {
				this.hide(level, id);
			} else if (wants) {
				player.connection.send(new ClientboundBundlePacket(follow));
			}
		}
	}

	private void hide(ServerLevel level, UUID id) {
		if (this.shown.remove(id) && this.entity != null) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null) {
				player.connection.send(new ClientboundRemoveEntitiesPacket(this.entity.getId()));
			}
		}
	}

	/** A player stops to track the wolf. */
	void untrack(ServerPlayer player) {
		this.seen.remove(player.getUUID());
		if (this.shown.remove(player.getUUID()) && this.entity != null) {
			player.connection.send(new ClientboundRemoveEntitiesPacket(this.entity.getId()));
		}
	}

	/** Sets the text and the look of the label. The entity reads them as it reads saved data. */
	private void apply(ServerLevel level, Component wanted) {
		var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag tag = new CompoundTag();
		tag.put("text", ComponentSerialization.CODEC.encodeStart(ops, wanted).getOrThrow());
		tag.putString("billboard", "center");
		tag.putInt("teleport_duration", TELEPORT_TICKS);
		this.entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
	}
}
