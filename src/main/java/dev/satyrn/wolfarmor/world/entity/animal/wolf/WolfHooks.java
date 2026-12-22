// Duck interface that the Wolf mixin implements. Code outside the mixin reads the state of a wolf through it.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.world.entity.animal.wolf.Wolf;

public interface WolfHooks {
	/** The mod state of the wolf. The code creates it on first use. */
	WolfData wolfarmor$data();

	/** Adds exhaustion to the hunger of the wolf. Nothing happens for a wild wolf or without the hunger option. */
	void wolfarmor$exhaust(float amount);

	static WolfData of(Wolf wolf) {
		return ((WolfHooks) wolf).wolfarmor$data();
	}
}
