// Pendulum of the totem that hangs from the collar of a wolf. One state for each wolf, advanced once per game tick on
// the client. The pivot is the collar. The wolf pushes the pivot, and the totem lags, swings and settles. The angles
// are in radians. The pitch is positive toward the front of the wolf. The roll is positive toward the left of the wolf.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class TotemSwing {
	/** Length of the pendulum in blocks. */
	private static final double LENGTH = 0.16;
	/** Gravity in blocks per second squared. */
	private static final double GRAVITY = 32.0;
	/** Damping in 1 per second. */
	private static final double DAMPING = 3.0;
	private static final double DT = 0.05;
	private static final double MAX_ANGLE = 1.2;
	private static final double MAX_ACCEL = 60.0;
	/**
	 * Distance in blocks from the turn axis of the wolf to the collar. A turn moves the collar to the side by this arm.
	 */
	private static final double COLLAR_ARM = 0.5;
	private static final Map<Integer, State> STATES = new HashMap<>();

	private TotemSwing() {
	}

	private static final class State {
		int lastTick = Integer.MIN_VALUE;
		double lastX;
		double lastZ;
		double velX;
		double velZ;
		float lastYaw;
		double yawRate;
		double pitch;
		double roll;
		double vPitch;
		double vRoll;
		double prevPitch;
		double prevRoll;
		long seen;
	}

	/** The pitch and the roll of the totem for this frame. Call it once for each frame. */
	public static float[] get(Wolf wolf, float partialTick) {
		State s = STATES.computeIfAbsent(wolf.getId(), id -> new State());
		s.seen = System.nanoTime();
		if (s.lastTick == Integer.MIN_VALUE || Math.abs(wolf.tickCount - s.lastTick) > 4) {
			s.lastTick = wolf.tickCount;
			s.lastX = wolf.getX();
			s.lastZ = wolf.getZ();
			s.velX = 0.0;
			s.velZ = 0.0;
			s.lastYaw = wolf.yBodyRot;
			s.yawRate = 0.0;
			s.pitch = 0.0;
			s.roll = 0.0;
			s.vPitch = 0.0;
			s.vRoll = 0.0;
			s.prevPitch = 0.0;
			s.prevRoll = 0.0;
		}
		for (int step = 0; s.lastTick < wolf.tickCount && step < 4; step++) {
			s.lastTick++;
			advance(s, wolf);
		}
		s.lastTick = wolf.tickCount;
		if (STATES.size() > 64) {
			STATES.values().removeIf(other -> s.seen - other.seen > 10_000_000_000L);
		}
		return new float[] {
			(float) Mth.lerp(partialTick, s.prevPitch, s.pitch),
			(float) Mth.lerp(partialTick, s.prevRoll, s.roll)
		};
	}

	public static void clear() {
		STATES.clear();
	}

	private static void advance(State s, Wolf wolf) {
		double vx = wolf.getX() - s.lastX;
		double vz = wolf.getZ() - s.lastZ;
		s.lastX = wolf.getX();
		s.lastZ = wolf.getZ();
		// blocks per tick squared to blocks per second squared
		double ax = (vx - s.velX) * 400.0;
		double az = (vz - s.velZ) * 400.0;
		s.velX = vx;
		s.velZ = vz;
		double yaw = Math.toRadians(wolf.yBodyRot);
		double forward = -Math.sin(yaw) * ax + Math.cos(yaw) * az;
		double left = Math.cos(yaw) * ax + Math.sin(yaw) * az;
		// A turn of the body swings the collar to the side. A turn to the right moves the collar to the right, which is
		// the negative left direction, so the totem lags to the left. The pendulum feels the change of the turn rate.
		double yawRate = Math.toRadians(Mth.wrapDegrees(wolf.yBodyRot - s.lastYaw));
		s.lastYaw = wolf.yBodyRot;
		left -= COLLAR_ARM * (yawRate - s.yawRate) * 400.0;
		s.yawRate = yawRate;
		forward = Mth.clamp(forward, -MAX_ACCEL, MAX_ACCEL);
		left = Mth.clamp(left, -MAX_ACCEL, MAX_ACCEL);
		s.prevPitch = s.pitch;
		s.prevRoll = s.roll;
		s.vPitch += (-GRAVITY / LENGTH * Math.sin(s.pitch) - forward / LENGTH * Math.cos(s.pitch)
			- DAMPING * s.vPitch) * DT;
		s.vRoll += (-GRAVITY / LENGTH * Math.sin(s.roll) - left / LENGTH * Math.cos(s.roll) - DAMPING * s.vRoll) * DT;
		s.pitch = Mth.clamp(s.pitch + s.vPitch * DT, -MAX_ANGLE, MAX_ANGLE);
		s.roll = Mth.clamp(s.roll + s.vRoll * DT, -MAX_ANGLE, MAX_ANGLE);
	}
}
