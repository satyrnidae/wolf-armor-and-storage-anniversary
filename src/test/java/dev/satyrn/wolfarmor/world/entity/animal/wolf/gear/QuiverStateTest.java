// Checks the quiver state of a wolf from the ammo count. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import org.junit.jupiter.api.Test;

class QuiverStateTest {
	@Test
	void noAmmoAndNoLauncherHidesTheQuiver() {
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(0, 64, false, false));
	}

	@Test
	void noAmmoWithALauncherInTheMainHandShowsAnEmptyQuiver() {
		assertEquals(0, DisplayItems.quiverState(0, 64, true, false));
	}

	@Test
	void theArrowsTurnOnAtEvenStepsAlongAStack() {
		int arrows = QuiverParts.ARROWS.size();
		for (int stack : new int[] {1, 16, 64, 99}) {
			for (int ammo = 1; ammo <= stack; ammo++) {
				// The arrow with the index k turns on when the ammo is more than k of the steps of a stack.
				int expected = 0;
				for (int k = 0; k < arrows; k++) {
					expected += ammo * arrows > k * stack ? 1 : 0;
				}
				assertEquals(expected, DisplayItems.quiverState(ammo, stack, false, false), ammo + " of " + stack);
			}
			// With a stack of 1, one ammo is a full stack and shows all arrows.
			assertEquals(stack == 1 ? arrows : 1, DisplayItems.quiverState(1, stack, true, false));
			assertEquals(arrows, DisplayItems.quiverState(stack, stack, false, false));
			assertEquals(arrows, DisplayItems.quiverState(2000, stack, true, false));
		}
	}

	@Test
	void aShieldHidesTheQuiver() {
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(30, 64, false, true));
		assertEquals(DisplayItems.QUIVER_HIDDEN, DisplayItems.quiverState(0, 64, true, true));
	}
}
