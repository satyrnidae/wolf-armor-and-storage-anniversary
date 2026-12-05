// Checks the pull of an orb toward a wolf. Plain math, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfXpPullTest {
	@Test
	void pullPowerIsTheVanillaFormula() {
		// (1 - distance / 8)^2 * 0.1
		assertEquals(0.1, WolfXp.pullPower(0.0), 1.0E-9);
		assertEquals(0.025, WolfXp.pullPower(4.0), 1.0E-9);
		assertEquals(0.0, WolfXp.pullPower(8.0), 1.0E-9);
		assertEquals(0.0, WolfXp.pullPower(12.0), 1.0E-9);
	}

	@Test
	void theNearerTakerWins() {
		assertTrue(WolfXp.wolfWins(4.0, 9.0));
		assertFalse(WolfXp.wolfWins(9.0, 4.0));
		assertTrue(WolfXp.wolfWins(4.0, Double.POSITIVE_INFINITY));
	}

	@Test
	void theGateAnswerExpiresAfterTwentyTicks() {
		assertFalse(WolfXp.gateStale(119, 100));
		assertTrue(WolfXp.gateStale(120, 100));
	}

	@Test
	void theSearchRunsEveryTenTicks() {
		assertTrue(WolfXp.searchTick(0));
		assertFalse(WolfXp.searchTick(7));
		assertTrue(WolfXp.searchTick(20));
	}
}
