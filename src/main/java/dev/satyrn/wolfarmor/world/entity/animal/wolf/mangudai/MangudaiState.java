// The state of the Mangudai rider of one wolf. It is not saved. A load starts with no rider, and the first check makes
// one.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.mangudai;

public final class MangudaiState {
	/**
	 * The part of the cycle that the rider is in. A crossbow loads in DRAW, holds in HOLD, and fires at the end of HOLD.
	 */
	public enum Phase {
		WAIT, DRAW, HOLD;

		public static Phase byId(int id) {
			Phase[] all = values();
			return id >= 0 && id < all.length ? all[id] : WAIT;
		}
	}

	/** The kind of the source item. NONE while there is no rider. */
	public MangudaiKind kind = MangudaiKind.NONE;
	/** The chest slot of the source item, or -1 while there is no rider. */
	public int slot = -1;
	public Phase phase = Phase.WAIT;
	/** The game time at which the phase began, and its length in ticks. The client plays the animation from them. */
	public long phaseStart;
	public int phaseLength;
	/** The count of shots since the rider appeared. */
	public int shots;
	/** Ticks until the next full check of the source and the ammo. */
	public int checkTimer;
	/** The ticks that the rider has stayed without a target. */
	public int idleTicks;
	/** The ticks that the rider stays for the current loss of the target. */
	public int graceTicks;
	/** True if the chest changed. The next tick checks the source and the ammo again. */
	public boolean dirty = true;
	/**
	 * The look of the rider in degrees, from its own eyes to the target. It has the world yaw and the pitch (up is
	 * negative).
	 */
	public float lookYaw;
	public float lookPitch;
	public float sentLookYaw;
	public float sentLookPitch;
	/** The state that the clients got last. */
	public MangudaiKind sentKind = MangudaiKind.NONE;
	public Phase sentPhase = Phase.WAIT;
	public long sentStart;

	public boolean present() {
		return this.kind != MangudaiKind.NONE;
	}

	public void beginPhase(Phase next, long gameTime, int length) {
		this.phase = next;
		this.phaseStart = gameTime;
		this.phaseLength = length;
	}

	public void reset() {
		this.kind = MangudaiKind.NONE;
		this.slot = -1;
		this.phase = Phase.WAIT;
		this.phaseStart = 0L;
		this.phaseLength = 0;
		this.shots = 0;
		this.idleTicks = 0;
		this.dirty = true;
	}
}
