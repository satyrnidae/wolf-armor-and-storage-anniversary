// Duck interface that the Wolf mixin implements. Code outside the mixin reads the state of a wolf through it.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.world.entity.animal.wolf.Wolf;

public interface WolfHooks {
	/** The mod state of the wolf. The code creates it on first use. */
	WolfData wolfarmor$data();

	static WolfData of(Wolf wolf) {
		return ((WolfHooks) wolf).wolfarmor$data();
	}
}
