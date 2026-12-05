// Checks the held kind of an item from its tags. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WolfHeldKindTest {
	@Test
	void eachTagGivesItsKind() {
		assertEquals(WolfGear.Held.SWORD, WolfGear.held(true, false, false));
		assertEquals(WolfGear.Held.SPEAR, WolfGear.held(false, true, false));
		assertEquals(WolfGear.Held.TRIDENT, WolfGear.held(false, false, true));
	}

	@Test
	void noTagGivesNone() {
		assertEquals(WolfGear.Held.NONE, WolfGear.held(false, false, false));
	}

	@Test
	void anItemInSeveralTagsTakesTheLongestReach() {
		// A pack may put an item in two tags. The trident wins over the spear, and the spear over the sword.
		assertEquals(WolfGear.Held.TRIDENT, WolfGear.held(true, true, true));
		assertEquals(WolfGear.Held.SPEAR, WolfGear.held(true, true, false));
	}
}
