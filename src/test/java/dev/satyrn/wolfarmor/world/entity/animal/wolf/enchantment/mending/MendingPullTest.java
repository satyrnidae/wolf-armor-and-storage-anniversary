// Checks the pull of an orb toward a wolf. Plain math, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MendingPullTest {
	@Test
	void pullPowerIsTheVanillaFormula() {
		// (1 - distance / 8)^2 * 0.1
		assertEquals(0.1, Mending.pullPower(0.0), 1.0E-9);
		assertEquals(0.025, Mending.pullPower(4.0), 1.0E-9);
		assertEquals(0.0, Mending.pullPower(8.0), 1.0E-9);
		assertEquals(0.0, Mending.pullPower(12.0), 1.0E-9);
	}

	@Test
	void theNearerTakerWins() {
		assertTrue(Mending.wolfWins(4.0, 9.0));
		assertFalse(Mending.wolfWins(9.0, 4.0));
		assertTrue(Mending.wolfWins(4.0, Double.POSITIVE_INFINITY));
	}

	@Test
	void theGateAnswerExpiresAfterTwentyTicks() {
		assertFalse(Mending.gateStale(119, 100));
		assertTrue(Mending.gateStale(120, 100));
	}

	@Test
	void theSearchRunsEveryTenTicks() {
		assertTrue(Mending.searchTick(0));
		assertFalse(Mending.searchTick(7));
		assertTrue(Mending.searchTick(20));
	}
}
