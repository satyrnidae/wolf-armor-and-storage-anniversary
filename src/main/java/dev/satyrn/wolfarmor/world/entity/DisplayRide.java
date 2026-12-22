// The ride of the display entities on a wolf. A client without the mod keeps the display entities as passengers of the
// wolf, so each display follows the wolf in each frame. The server never adds a real passenger. This class builds the
// passenger packet and the offset that cancels the riding position.
package dev.satyrn.wolfarmor.world.entity;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class DisplayRide {
	private DisplayRide() {
	}

	/** The vector from the position of the wolf to the place where the client puts a passenger. */
	public static Vec3 seat(Vec3 ridingPosition, Vec3 wolfPosition) {
		return ridingPosition.subtract(wolfPosition);
	}

	/** The seat of a display. The display is not a real passenger, so the client uses the first attachment point. */
	public static Vec3 seat(Entity wolf, Entity display) {
		return seat(wolf.getPassengerRidingPosition(display), wolf.position());
	}

	/** The matrix of a display with the move of minus the seat in front of the placement. */
	public static Matrix4f moved(Matrix4f placement, Vec3 seat) {
		return new Matrix4f().translation((float) -seat.x, (float) -seat.y, (float) -seat.z).mul(placement);
	}

	/**
	 * A passenger packet with the real passengers first and the display ids after them. The constructor of the packet
	 * needs a real entity, so the packet is read from its own codec.
	 */
	public static ClientboundSetPassengersPacket passengersPacket(int vehicle, int[] real, int[] displays) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		buf.writeVarInt(vehicle);
		buf.writeVarIntArray(concat(real, displays));
		return ClientboundSetPassengersPacket.STREAM_CODEC.decode(buf);
	}

	/** The packet for a wolf. The real passengers of the wolf come first. */
	public static ClientboundSetPassengersPacket passengersPacket(Entity wolf, int[] displays) {
		return passengersPacket(wolf.getId(), wolf.getPassengers().stream().mapToInt(Entity::getId).toArray(), displays);
	}

	private static int[] concat(int[] a, int[] b) {
		int[] out = new int[a.length + b.length];
		System.arraycopy(a, 0, out, 0, a.length);
		System.arraycopy(b, 0, out, a.length, b.length);
		return out;
	}
}
