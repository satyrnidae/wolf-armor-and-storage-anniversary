// Checks the back pose of an item from its tags. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WolfBackPoseTest {
	@Test
	void eachTagGivesItsPose() {
		assertEquals(WolfGear.Back.SLUNG, WolfGear.back(true, false, false, false));
		assertEquals(WolfGear.Back.POLEARM, WolfGear.back(false, true, false, false));
		assertEquals(WolfGear.Back.ANGLE_OFFSET, WolfGear.back(false, false, true, false));
	}

	@Test
	void aLauncherOutsideTheTagsUsesTheSlungPose() {
		// A modded bow that no tag lists still lies on the back.
		assertEquals(WolfGear.Back.SLUNG, WolfGear.back(false, false, false, true));
	}

	@Test
	void anItemOutsideAllTagsHasNoPose() {
		assertEquals(WolfGear.Back.NONE, WolfGear.back(false, false, false, false));
	}

	@Test
	void aTagWinsOverTheLauncherFallback() {
		assertEquals(WolfGear.Back.ANGLE_OFFSET, WolfGear.back(false, false, true, true));
		assertEquals(WolfGear.Back.POLEARM, WolfGear.back(true, true, false, true));
	}
}
