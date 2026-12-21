// Checks the back pose of an item from its tags. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BackPoseTest {
	@Test
	void eachTagGivesItsPose() {
		assertEquals(Gear.Back.SLUNG, Gear.back(true, false, false, false));
		assertEquals(Gear.Back.POLEARM, Gear.back(false, true, false, false));
		assertEquals(Gear.Back.ANGLE_OFFSET, Gear.back(false, false, true, false));
	}

	@Test
	void aLauncherOutsideTheTagsUsesTheSlungPose() {
		// A modded bow that no tag lists still lies on the back.
		assertEquals(Gear.Back.SLUNG, Gear.back(false, false, false, true));
	}

	@Test
	void anItemOutsideAllTagsHasNoPose() {
		assertEquals(Gear.Back.NONE, Gear.back(false, false, false, false));
	}

	@Test
	void aTagWinsOverTheLauncherFallback() {
		assertEquals(Gear.Back.ANGLE_OFFSET, Gear.back(false, false, true, true));
		assertEquals(Gear.Back.POLEARM, Gear.back(true, true, false, true));
	}
}
