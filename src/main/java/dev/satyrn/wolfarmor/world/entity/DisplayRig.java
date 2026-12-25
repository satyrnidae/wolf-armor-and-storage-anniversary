// The display entities of one wolf for the players without the mod. A player with the mod sees the items with the
// render layers. A player without the mod sees item display entities, which exist only in packets. The server never
// adds them to a level. The rig finds the items of the wolf and builds one display entity for each item. It sends the
// changes to each player that tracks the wolf and has no mod. The rig is not saved with the wolf.
package dev.satyrn.wolfarmor.world.entity;

import com.mojang.math.Transformation;
import dev.satyrn.wolfarmor.WolfArmorMod;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.ClientSupport;
import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiTiming;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

public final class DisplayRig {
	/** The rig checks the wolf each tick. */
	private static final int INTERVAL = 1;
	/** The client smooths a turn over this many ticks. */
	private static final int TELEPORT_TICKS = 1;
	/**
	 * The entities show the yaw that the wolf had this many ticks ago. The client turns the body of a wolf with a delay,
	 * because the server sends its turn each 3 ticks and the client smooths it. Without this delay, the items turn first.
	 */
	private static final int DELAY_TICKS = 2;
	/** The rig sends the passenger packet in this many ticks after a change. */
	private static final int PASSENGER_SENDS = 2;
	/** The chance of a potion particle in each tick, for a quiver of tipped arrows. */
	private static final float QUIVER_PARTICLE_CHANCE = 0.25F;
	/** The head angle that the mouth item follows has this step in degrees. A small step costs many packets. */
	private static final float HEAD_STEP = 2.5F;

	/** One place on the wolf. */
	enum Slot {
		MOUTH, SHIELD, SLUNG, SIDE_1, SIDE_2, CHARM, CHEST_LEFT, CHEST_RIGHT, RIDER, RIDER_ITEM, QUIVER
	}

	/** What a slot must show. That is the item, how to draw the item and where it sits. */
	private record Desired(ItemStack stack, ItemDisplayContext context, org.joml.Matrix4f matrix) {
	}

	private static final class Entry {
		final Display.ItemDisplay entity;
		Desired shown;

		Entry(Display.ItemDisplay entity) {
			this.entity = entity;
		}
	}

	private final Map<Slot, Entry> entries = new EnumMap<>(Slot.class);
	/** The players that have the entities now. */
	private final Set<UUID> viewers = new HashSet<>();
	/** The yaw of the wolf in the last ticks, the oldest first. */
	private final java.util.ArrayDeque<Float> yaws = new java.util.ArrayDeque<>();
	private float sentYaw = Float.NaN;
	/** The passenger ids that the viewers have now. A change of them needs a new passenger packet. */
	private int[] sentPassengers = new int[0];
	/** The number of ticks in which the rig still sends the passenger packet. */
	private int passengerRepeats;
	/** The display items of the wolf in the last pass. The particles of the quiver read them. */
	private DisplayItems lastDisplay = DisplayItems.EMPTY;

	/** Runs once each tick on the server for a wolf. */
	public static void tick(Wolf wolf) {
		if (!WolfConfig.displayEntities || wolf.tickCount % INTERVAL != 0 || !(wolf.level() instanceof ServerLevel level)) {
			return;
		}
		WolfData data = WolfHooks.of(wolf);
		List<ServerPlayer> targets = new ArrayList<>();
		for (ServerPlayer player : PlayerLookup.tracking(wolf)) {
			if (!ClientSupport.hasMod(player)) {
				targets.add(player);
			}
		}
		if (targets.isEmpty() && (data.rig == null || data.rig.viewers.isEmpty())) {
			if (data.rig != null) {
				// Old angles must not delay the first view.
				data.rig.yaws.clear();
			}
			return;
		}
		if (data.rig == null) {
			data.rig = new DisplayRig();
		}
		data.rig.update(wolf, level, targets);
	}

	/** A player stops to track the wolf. The player gets no more packets, so the rig removes the entities at once. */
	public static void untrack(ServerPlayer player, Wolf wolf) {
		DisplayRig rig = WolfHooks.of(wolf).rig;
		if (rig == null) {
			return;
		}
		if (rig.viewers.remove(player.getUUID())) {
			player.connection.send(rig.removePacket());
		}
	}

	private void update(Wolf wolf, ServerLevel level, List<ServerPlayer> targets) {
		this.yaws.addLast(wolf.yBodyRot);
		while (this.yaws.size() > DELAY_TICKS + 1) {
			this.yaws.removeFirst();
		}
		float yaw = this.yaws.peekFirst();
		Vec3 seat = DisplayRide.seat(wolf, wolf);
		Vec3 at = wolf.position().add(seat);
		Set<UUID> present = new HashSet<>();
		for (ServerPlayer player : targets) {
			present.add(player.getUUID());
		}
		// A player that left the area, changed the client or went offline.
		for (UUID id : new ArrayList<>(this.viewers)) {
			if (!present.contains(id)) {
				this.viewers.remove(id);
				ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
				if (player != null) {
					player.connection.send(this.removePacket());
				}
			}
		}

		Map<Slot, Desired> desired = wolf.isAlive() && !wolf.isBaby() && !wolf.isInvisible()
			? this.desired(wolf, seat) : Map.of();
		List<Packet<? super ClientGamePacketListener>> changes = new ArrayList<>();
		for (Slot slot : Slot.values()) {
			Entry entry = this.entries.get(slot);
			Desired want = desired.get(slot);
			if (want == null) {
				if (entry != null) {
					changes.add(new ClientboundRemoveEntitiesPacket(entry.entity.getId()));
					this.entries.remove(slot);
				}
			} else if (entry == null) {
				Display.ItemDisplay display = EntityTypes.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
				Entry created = display == null ? null : new Entry(display);
				if (created == null || !apply(created, want, level)) {
					continue;
				}
				this.entries.put(slot, created);
				changes.addAll(this.spawnPackets(created, at, yaw));
			} else if (!same(entry.shown, want)) {
				apply(entry, want, level);
				List<SynchedEntityData.DataValue<?>> dirty = entry.entity.getEntityData().packDirty();
				if (dirty != null) {
					changes.add(new ClientboundSetEntityDataPacket(entry.entity.getId(), dirty));
				}
			}
		}
		// A display rides the wolf, so the client moves it. Only a turn needs a packet.
		if (yawDue(this.sentYaw, yaw)) {
			for (Entry entry : this.entries.values()) {
				changes.add(yawPacket(entry.entity.getId(), yaw));
			}
			this.sentYaw = yaw;
		}
		// The passenger packet of the server removes the displays on the client, so the rig sends its own packet again.
		// The server may send its packet after the rig in the same tick, so the rig sends once more in the next tick.
		int[] passengers = this.passengerIds(wolf);
		if (!java.util.Arrays.equals(passengers, this.sentPassengers)) {
			this.passengerRepeats = passengers.length > 0 || this.sentPassengers.length > 0 ? PASSENGER_SENDS : 0;
			this.sentPassengers = passengers;
		}
		if (this.passengerRepeats > 0) {
			this.passengerRepeats--;
			changes.add(this.passengersPacket(wolf));
		}
		if (!changes.isEmpty()) {
			ClientboundBundlePacket bundle = new ClientboundBundlePacket(changes);
			for (UUID id : this.viewers) {
				ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
				if (player != null) {
					player.connection.send(bundle);
				}
			}
		}

		this.particles(wolf, level, targets);

		// A new player gets all entities. The entities that were new in this pass are in the list too.
		for (ServerPlayer player : targets) {
			if (this.viewers.add(player.getUUID()) && !this.entries.isEmpty()) {
				List<Packet<? super ClientGamePacketListener>> spawn = new ArrayList<>();
				for (Entry entry : this.entries.values()) {
					spawn.addAll(this.spawnPackets(entry, at, yaw));
				}
				spawn.add(this.passengersPacket(wolf));
				player.connection.send(new ClientboundBundlePacket(spawn));
			}
		}
	}

	private ClientboundRemoveEntitiesPacket removePacket() {
		return new ClientboundRemoveEntitiesPacket(this.entries.values().stream().mapToInt(e -> e.entity.getId()).toArray());
	}

	private int[] displayIds() {
		return this.entries.values().stream().mapToInt(e -> e.entity.getId()).toArray();
	}

	/** The ids of the real passengers and the displays, in the order of the passenger packet. */
	private int[] passengerIds(Wolf wolf) {
		int[] real = wolf.getPassengers().stream().mapToInt(net.minecraft.world.entity.Entity::getId).toArray();
		int[] shown = this.displayIds();
		int[] all = java.util.Arrays.copyOf(real, real.length + shown.length);
		System.arraycopy(shown, 0, all, real.length, shown.length);
		return all;
	}

	private ClientboundSetPassengersPacket passengersPacket(Wolf wolf) {
		return DisplayRide.passengersPacket(wolf, this.displayIds());
	}

	private List<Packet<? super ClientGamePacketListener>> spawnPackets(Entry entry, Vec3 at, float yaw) {
		Display.ItemDisplay entity = entry.entity;
		List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>();
		packets.add(new ClientboundAddEntityPacket(entity.getId(), entity.getUUID(), at.x, at.y, at.z, 0.0F, yaw,
			entity.getType(), 0, Vec3.ZERO, 0.0D));
		List<SynchedEntityData.DataValue<?>> values = entity.getEntityData().getNonDefaultValues();
		if (values != null) {
			packets.add(new ClientboundSetEntityDataPacket(entity.getId(), values));
		}
		return packets;
	}

	/** A packet that sets only the yaw. The relative flags keep the position that the ride gives. */
	static ClientboundTeleportEntityPacket yawPacket(int id, float yaw) {
		return ClientboundTeleportEntityPacket.teleport(id, new PositionMoveRotation(Vec3.ZERO, Vec3.ZERO, yaw, 0.0F),
			Set.of(Relative.X, Relative.Y, Relative.Z), false);
	}

	static boolean yawDue(float sent, float yaw) {
		return Float.isNaN(sent) || sent != yaw;
	}

	private static boolean same(Desired a, Desired b) {
		return a != null && ItemStack.matches(a.stack, b.stack) && a.context == b.context && a.matrix.equals(b.matrix);
	}

	/**
	 * Sets the item, the way to draw it and the transformation of the entity. The entity reads them as it reads the saved
	 * data, because the setters of the display are not public. The entity marks the data that changed.
	 */
	private static boolean apply(Entry entry, Desired want, ServerLevel level) {
		var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag tag = new CompoundTag();
		try {
			tag.put("item", ItemStack.CODEC.encodeStart(ops, want.stack).getOrThrow());
			tag.put("item_display", ItemDisplayContext.CODEC.encodeStart(NbtOps.INSTANCE, want.context).getOrThrow());
			tag.put("transformation", Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE,
				new Transformation(want.matrix)).getOrThrow());
		} catch (RuntimeException e) {
			// The slot keeps what it showed. It is not tried again until the wanted item changes.
			WolfArmorMod.LOGGER.warn("The item {} cannot be shown on a display entity.", want.stack, e);
			entry.shown = want;
			return false;
		}
		tag.putInt("teleport_duration", TELEPORT_TICKS);
		// A change of the transformation, for example the tilt of the head, moves over some ticks.
		tag.putInt("interpolation_duration", TELEPORT_TICKS);
		tag.putInt("start_interpolation", 0);
		entry.entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		entry.shown = want;
		return true;
	}

	private static float step(float angle) {
		return Math.round(angle / HEAD_STEP) * HEAD_STEP;
	}

	private Map<Slot, Desired> desired(Wolf wolf, Vec3 seat) {
		WolfData data = WolfHooks.of(wolf);
		DisplayItems display = DisplayItems.of(wolf);
		this.lastDisplay = display;
		boolean sitting = wolf.isInSittingPose();
		boolean left = wolf.isLeftHanded();
		Map<Slot, Desired> map = new EnumMap<>(Slot.class);

		// The rules are the rules of the extract step of the client, WolfRendererMixin.
		ItemStack main = wolf.getMainHandItem();
		boolean hangs = DisplayItems.sideMounted(main.is(WolfArmorItemTags.ON_BACK_HUNG_FROM_SIDE),
			main.is(WolfArmorItemTags.MAIN_HAND), false);
		ItemStack shown = Gear.isBackItem(main) || hangs || DisplayItems.mainHandOnBack(main, wolf.level())
			? ItemStack.EMPTY : main;
		if (!shown.isEmpty()) {
			Gear.Held shownHeld = Gear.held(shown);
			boolean trident = shownHeld == Gear.Held.TRIDENT;
			boolean spear = shownHeld == Gear.Held.SPEAR;
			boolean tool = shown.has(DataComponents.TOOL) || shown.has(DataComponents.WEAPON);
			boolean axe = shown.is(WolfArmorItemTags.HELD_BY_HANDLE)
				|| tool && shownHeld != Gear.Held.SWORD && !spear && !trident;
			float headYaw = step(Mth.wrapDegrees(wolf.getYHeadRot() - wolf.yBodyRot));
			float headPitch = step(wolf.getXRot());
			float headRoll = step((float) Math.toDegrees(wolf.getHeadRollAngle(1.0F)));
			map.put(Slot.MOUTH, new Desired(shown.copyWithCount(1),
				spear || trident ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.GROUND,
				ItemPlacement.mouth(headYaw, headPitch, headRoll, left, tool, spear, trident, axe,
					spear ? ItemPlacement.jab(wolf.getSwingAnimation(0.0F)) : 0.0F)));
		}

		var shieldSlot = Gear.shieldSlot(wolf);
		if (shieldSlot != null) {
			map.put(Slot.SHIELD, new Desired(wolf.getItemBySlot(shieldSlot).copyWithCount(1), ItemDisplayContext.GROUND,
				ItemPlacement.shield(sitting)));
		}
		if (!display.slung().isEmpty()) {
			Gear.Back slungBack = Gear.back(display.slung());
			if (slungBack == Gear.Back.POLEARM) {
				// A spear or a trident on the back uses the long held model.
				map.put(Slot.SLUNG, new Desired(display.slung(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
					ItemPlacement.slungPolearm(sitting)));
			} else {
				map.put(Slot.SLUNG, new Desired(display.slung(), ItemDisplayContext.GROUND,
					ItemPlacement.slung(sitting, slungBack == Gear.Back.ANGLE_OFFSET)));
			}
		}
		// The first tool hangs on the side of the hand of the wolf. The second tool hangs on the other side.
		if (!display.side1().isEmpty()) {
			map.put(Slot.SIDE_1, new Desired(display.side1(), ItemDisplayContext.GROUND,
				ItemPlacement.hung(sitting, left ? 1.0F : -1.0F)));
		}
		if (!display.side2().isEmpty()) {
			map.put(Slot.SIDE_2, new Desired(display.side2(), ItemDisplayContext.GROUND,
				ItemPlacement.hung(sitting, left ? -1.0F : 1.0F)));
		}
		if (!display.charm().isEmpty()) {
			map.put(Slot.CHARM, new Desired(display.charm(), ItemDisplayContext.GROUND, ItemPlacement.charm(sitting)));
		}
		if (data.hasChest()) {
			String chest = ChestTextureLookup.model(ChestVariant.of(data), ChestTextureLookup.weathering(data));
			map.put(Slot.CHEST_LEFT, new Desired(pack(chest + "_left"), ItemDisplayContext.NONE,
				ItemPlacement.chestPack(sitting, true)));
			map.put(Slot.CHEST_RIGHT, new Desired(pack(chest + "_right"), ItemDisplayContext.NONE,
				ItemPlacement.chestPack(sitting, false)));
		}
		this.rider(wolf, data, map);
		quiver(display, sitting, quiverAside(wolf, data), map);
		map.replaceAll((slot, want) -> new Desired(want.stack, want.context, DisplayRide.moved(want.matrix, seat)));
		return map;
	}

	/** A rider or a shield on the back moves the quiver to the side. */
	private static boolean quiverAside(Wolf wolf, WolfData data) {
		return data.mangudai.present() || Gear.shieldSlot(wolf) != null;
	}

	/**
	 * The quiver. One display entity draws the body, the strap and the arrows. A rider or a shield picks its own model. The model
	 * has the number of arrows that the state of the quiver gives. The ammo item gives the style of the arrows. A
	 * tipped arrow keeps its potion, so the tips take the color of the potion.
	 */
	private static void quiver(DisplayItems display, boolean sitting, boolean aside, Map<Slot, Desired> map) {
		int shown = display.quiver();
		if (shown < 0) {
			return;
		}
		QuiverParts.Style style = QuiverParts.Style.of(display.ammo());
		ItemStack stack = new ItemStack(style == QuiverParts.Style.TIPPED ? Items.TIPPED_ARROW : Items.ARROW);
		stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("wolfarmor",
			QuiverParts.modelName(style, shown, aside)));
		if (style == QuiverParts.Style.TIPPED) {
			stack.set(DataComponents.POTION_CONTENTS, display.ammo().get(DataComponents.POTION_CONTENTS));
		}
		map.put(Slot.QUIVER, new Desired(stack, ItemDisplayContext.NONE, QuiverParts.frame(sitting)));
	}

	/**
	 * The potion particles of a quiver of tipped arrows, for the players without the mod. A client with the mod makes
	 * its own particles. The server sends them to each player of the rig, and not to the other players.
	 */
	private void particles(Wolf wolf, ServerLevel level, List<ServerPlayer> targets) {
		DisplayItems display = this.lastDisplay;
		if (display.quiver() <= 0 || !display.ammo().is(Items.TIPPED_ARROW) || !wolf.isAlive() || wolf.isBaby()
			|| wolf.isInvisible() || wolf.getRandom().nextFloat() > QUIVER_PARTICLE_CHANCE) {
			return;
		}
		var contents = display.ammo().get(DataComponents.POTION_CONTENTS);
		int color = contents == null ? 0xFFFFFF : contents.getColorOr(0xFFFFFF);
		Vec3 at = QuiverParts.particleAt(wolf.position(), wolf.yBodyRot, wolf.isInSittingPose(),
			quiverAside(wolf, WolfHooks.of(wolf)), wolf.getRandom());
		var particle = net.minecraft.core.particles.ColorParticleOption.create(
			net.minecraft.core.particles.ParticleTypes.ENTITY_EFFECT, net.minecraft.util.ARGB.opaque(color));
		for (ServerPlayer player : targets) {
			level.sendParticles(player, particle, false, false, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
		}
	}

	/**
	 * The Mangudai rider and the weapon in its hands. The rider turns with the head of the wolf and has no arm animation.
	 * The weapon shows the pull stage of the phase with an item model of the resource pack.
	 */
	private void rider(Wolf wolf, WolfData data, Map<Slot, Desired> map) {
		MangudaiState rider = data.mangudai;
		if (!rider.present()) {
			return;
		}
		float headYaw = step(Mth.wrapDegrees(wolf.getYHeadRot() - wolf.yBodyRot));
		// The rider has the glint of an enchanted item.
		ItemStack body = pack(RiderBoxes.modelName(rider.kind));
		body.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		map.put(Slot.RIDER, new Desired(body, ItemDisplayContext.NONE, ItemPlacement.rider(headYaw)));
		ItemStack held = Mangudai.held(wolf, data).copyWithCount(1);
		if (held.isEmpty()) {
			return;
		}
		double progress = rider.phaseLength <= 0 ? 1.0D
			: (wolf.level().getGameTime() - rider.phaseStart) / (double) rider.phaseLength;
		String stage = MangudaiTiming.stage(rider.kind, rider.phase, progress);
		if (stage != null) {
			held.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("wolfarmor", stage));
		}
		map.put(Slot.RIDER_ITEM, new Desired(held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
			ItemPlacement.riderItem(headYaw, rider.kind == MangudaiKind.TRIDENT,
				rider.kind == MangudaiKind.CROSSBOW && rider.phase == MangudaiState.Phase.DRAW,
				rider.kind == MangudaiKind.SPEAR && rider.phase != MangudaiState.Phase.WAIT,
				rider.kind == MangudaiKind.SPEAR && rider.phase == MangudaiState.Phase.HOLD
					? ItemPlacement.jab((float) progress) : 0.0F)));
	}

	/** A chest item with the item model of one pack. The resource pack has the model. */
	private static ItemStack pack(String model) {
		ItemStack stack = new ItemStack(Items.CHEST);
		stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("wolfarmor", model));
		return stack;
	}
}
