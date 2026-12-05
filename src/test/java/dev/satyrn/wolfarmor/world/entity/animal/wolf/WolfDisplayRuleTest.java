// Checks which items mount on the side of a wolf. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfDisplayRuleTest {
	@Test
	void anItemOfTheChestIsMountedIfItIsInTheSideMountTag() {
		assertTrue(WolfDisplay.sideMounted(true, true, true));
		assertTrue(WolfDisplay.sideMounted(true, false, true));
		assertFalse(WolfDisplay.sideMounted(false, false, true));
	}

	@Test
	void aHandItemIsMountedOnlyIfTheMainHandRefusesIt() {
		// A pickaxe that a command put in the hand hangs. An axe in the hand stays in the mouth.
		assertTrue(WolfDisplay.sideMounted(true, false, false));
		assertFalse(WolfDisplay.sideMounted(true, true, false));
	}
}
