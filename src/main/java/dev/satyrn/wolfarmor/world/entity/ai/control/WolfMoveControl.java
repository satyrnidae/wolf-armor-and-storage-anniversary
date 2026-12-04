// The move control of a wolf. It fixes the vanilla strafe, which leaves the sideways move on after the strafe ends.
// It also limits the turn of the wolf in a charge, so the wolf runs a wide arc and cannot change direction at once.
package dev.satyrn.wolfarmor.world.entity.ai.control;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfMoveControl extends MoveControl<Wolf> {
	/** The most that the wolf may turn in one tick, in degrees. Zero or less means no limit. */
	private float turnLimit;

	public WolfMoveControl(Wolf wolf) {
		super(wolf);
	}

	/** Sets the most that the wolf may turn in one tick, in degrees. Zero or less removes the limit. */
	public void limitTurn(float degrees) {
		this.turnLimit = degrees;
	}

	/** The vanilla tick never clears the sideways move. Without a strafe in this tick, the wolf must not go sideways. */
	@Override
	public void tick() {
		boolean strafing = this.operation == Operation.STRAFE;
		float before = this.mob.getYRot();
		super.tick();
		if (this.turnLimit > 0.0F) {
			float turn = Mth.wrapDegrees(this.mob.getYRot() - before);
			this.mob.setYRot(before + Mth.clamp(turn, -this.turnLimit, this.turnLimit));
		}
		if (!strafing) {
			this.mob.setXxa(0.0F);
		}
	}

}
