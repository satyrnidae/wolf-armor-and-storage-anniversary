// Checks the pure parts of the display entity ride. The passenger packet must list the real passengers before the
// displays. The seat move must keep each item at the place that the old matrix gave.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class DisplayRideTest {
	@Test
	void packetListsRealPassengersFirst() {
		var packet = DisplayRide.passengersPacket(7, new int[] {3, 4}, new int[] {10, 11, 12});
		assertEquals(7, packet.getVehicle());
		assertArrayEquals(new int[] {3, 4, 10, 11, 12}, packet.getPassengers());
	}

	@Test
	void packetWithNoDisplaysHoldsOnlyRealPassengers() {
		var packet = DisplayRide.passengersPacket(7, new int[] {3}, new int[0]);
		assertArrayEquals(new int[] {3}, packet.getPassengers());
	}

	@Test
	void seatIsRidingPositionMinusPosition() {
		Vec3 seat = DisplayRide.seat(new Vec3(10.0D, 65.85D, -3.0D), new Vec3(10.0D, 64.0D, -3.0D));
		assertEquals(0.0D, seat.x, 1.0E-9D);
		assertEquals(1.85D, seat.y, 1.0E-9D);
		assertEquals(0.0D, seat.z, 1.0E-9D);
	}

	@Test
	void movedMatrixCancelsTheSeat() {
		Matrix4f placement = ItemPlacement.slung(false, false);
		Vec3 seat = new Vec3(0.0D, 0.85D, 0.0D);
		Vector3f old = placement.transformPosition(new Vector3f(0.1F, 0.2F, 0.3F));
		Vector3f now = DisplayRide.moved(placement, seat).transformPosition(new Vector3f(0.1F, 0.2F, 0.3F));
		// The display sits at the seat, so the world place is the seat plus the new result.
		assertEquals(old.x, now.x, 1.0E-5F);
		assertEquals(old.y, now.y + (float) seat.y, 1.0E-5F);
		assertEquals(old.z, now.z, 1.0E-5F);
	}

	@Test
	void seatMoveHoldsForAYawedWolf() {
		Matrix4f placement = ItemPlacement.shield(false);
		Vec3 seat = new Vec3(0.0D, 0.6D, 0.0D);
		for (float yaw : new float[] {0.0F, 90.0F}) {
			Matrix4f turn = new Matrix4f().rotationY((float) Math.toRadians(-yaw));
			Vector3f old = turn.transformPosition(placement.transformPosition(new Vector3f(0.0F, 0.0F, 0.0F)));
			Vector3f now = turn.transformPosition(DisplayRide.moved(placement, seat).transformPosition(new Vector3f()));
			assertEquals(old.x, now.x, 1.0E-5F);
			assertEquals(old.y, now.y + (float) seat.y, 1.0E-5F);
			assertEquals(old.z, now.z, 1.0E-5F);
		}
	}
}
