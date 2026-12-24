// Checks the quiver state of a wolf from the ammo count. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class QuiverStateTest {
	@Test
	void noAmmoAndNoLauncherHidesTheQuiver() {
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(0, false, false, false));
	}

	@Test
	void noAmmoWithALauncherInTheMainHandShowsAnEmptyQuiver() {
		assertEquals(0, DisplayItems.quiverState(0, true, false, false));
	}

	@Test
	void theCountSetsTheNumberOfArrows() {
		assertEquals(1, DisplayItems.quiverState(1, false, false, false));
		assertEquals(1, DisplayItems.quiverState(20, false, false, false));
		assertEquals(2, DisplayItems.quiverState(21, false, false, false));
		assertEquals(2, DisplayItems.quiverState(40, true, false, false));
		assertEquals(3, DisplayItems.quiverState(41, false, false, false));
		assertEquals(3, DisplayItems.quiverState(2000, true, false, false));
	}

	@Test
	void aShieldHidesTheQuiver() {
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(30, false, true, false));
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(0, true, true, false));
	}

	@Test
	void aMangudaiRiderHidesTheQuiver() {
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(30, true, false, true));
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(0, true, false, true));
	}
}
