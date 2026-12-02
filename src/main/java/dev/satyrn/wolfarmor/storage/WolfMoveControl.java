// The move control of a wolf. It fixes the vanilla strafe, which leaves the sideways move on after the strafe ends.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfMoveControl extends MoveControl<Wolf> {
	public WolfMoveControl(Wolf wolf) {
		super(wolf);
	}

	/** The vanilla tick never clears the sideways move. Without a strafe in this tick, the wolf must not go sideways. */
	@Override
	public void tick() {
		boolean strafing = this.operation == Operation.STRAFE;
		super.tick();
		if (!strafing) {
			this.mob.setXxa(0.0F);
		}
	}

}
