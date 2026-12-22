// Checks which hand gives the charm of a wolf. The chest is not an input. Plain logic, so the test needs no bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems.CharmHand;
import org.junit.jupiter.api.Test;

class CharmSourceTest {
	@Test
	void anOffHandTotemWins() {
		assertEquals(CharmHand.OFF, DisplayItems.charmHand(true, true, true, true, true));
	}

	@Test
	void aMainHandCharmWithProtectionBeatsAPlainOffHandCharm() {
		assertEquals(CharmHand.MAIN, DisplayItems.charmHand(false, true, false, true, true));
	}

	@Test
	void aPlainCharmIsTheFallbackAndTheOffHandWinsTheTie() {
		assertEquals(CharmHand.OFF, DisplayItems.charmHand(false, true, false, true, false));
		assertEquals(CharmHand.MAIN, DisplayItems.charmHand(false, false, false, true, false));
	}

	@Test
	void noCharmInTheHandsGivesNoCharm() {
		// A totem in the chest is not an input, so the wolf has no charm.
		assertEquals(CharmHand.NONE, DisplayItems.charmHand(false, false, false, false, false));
	}
}
