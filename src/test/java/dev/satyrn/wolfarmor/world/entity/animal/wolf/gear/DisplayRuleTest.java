// Checks which items mount on the side of a wolf. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DisplayRuleTest {
	@Test
	void anItemOfTheChestIsMountedIfItIsInTheSideMountTag() {
		assertTrue(DisplayItems.sideMounted(true, true, true));
		assertTrue(DisplayItems.sideMounted(true, false, true));
		assertFalse(DisplayItems.sideMounted(false, false, true));
	}

	@Test
	void aHandItemIsMountedOnlyIfTheMainHandRefusesIt() {
		// A pickaxe that a command put in the hand hangs. An axe in the hand stays in the mouth.
		assertTrue(DisplayItems.sideMounted(true, false, false));
		assertFalse(DisplayItems.sideMounted(true, true, false));
	}
}
