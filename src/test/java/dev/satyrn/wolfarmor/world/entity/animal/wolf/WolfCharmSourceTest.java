// Checks which hand gives the charm of a wolf. The chest is not an input. Plain logic, so the test needs no bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfDisplay.CharmHand;
import org.junit.jupiter.api.Test;

class WolfCharmSourceTest {
	@Test
	void anOffHandTotemWins() {
		assertEquals(CharmHand.OFF, WolfDisplay.charmHand(true, true, true, true, true));
	}

	@Test
	void aMainHandCharmWithProtectionBeatsAPlainOffHandCharm() {
		assertEquals(CharmHand.MAIN, WolfDisplay.charmHand(false, true, false, true, true));
	}

	@Test
	void aPlainCharmIsTheFallbackAndTheOffHandWinsTheTie() {
		assertEquals(CharmHand.OFF, WolfDisplay.charmHand(false, true, false, true, false));
		assertEquals(CharmHand.MAIN, WolfDisplay.charmHand(false, false, false, true, false));
	}

	@Test
	void noCharmInTheHandsGivesNoCharm() {
		// A totem in the chest is not an input, so the wolf has no charm.
		assertEquals(CharmHand.NONE, WolfDisplay.charmHand(false, false, false, false, false));
	}
}
