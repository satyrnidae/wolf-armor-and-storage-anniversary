// Checks the held kind of an item from its tags. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeldKindTest {
	@Test
	void eachTagGivesItsKind() {
		assertEquals(Gear.Held.SWORD, Gear.held(true, false, false));
		assertEquals(Gear.Held.SPEAR, Gear.held(false, true, false));
		assertEquals(Gear.Held.TRIDENT, Gear.held(false, false, true));
	}

	@Test
	void noTagGivesNone() {
		assertEquals(Gear.Held.NONE, Gear.held(false, false, false));
	}

	@Test
	void anItemInSeveralTagsTakesTheLongestReach() {
		// A pack may put an item in two tags. The trident wins over the spear, and the spear over the sword.
		assertEquals(Gear.Held.TRIDENT, Gear.held(true, true, true));
		assertEquals(Gear.Held.SPEAR, Gear.held(true, true, false));
	}
}
