// Checks the main hand rule of the wolf. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.inventory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfGearRulesTest {
	@Test
	void foodWeaponAndAxeFit() {
		assertTrue(WolfGearRules.fitsMainHand(false, true, false, false, false));
		assertTrue(WolfGearRules.fitsMainHand(false, false, true, false, false));
		assertTrue(WolfGearRules.fitsMainHand(false, false, false, true, false));
	}

	@Test
	void aLauncherNeverFits() {
		assertFalse(WolfGearRules.fitsMainHand(true, true, true, true, false));
	}

	@Test
	void pickaxesShovelsAndHoesNeverFit() {
		// These tools carry the weapon component, but they are no weapons for a wolf.
		assertFalse(WolfGearRules.fitsMainHand(false, false, true, false, true));
	}

	@Test
	void otherItemsDoNotFit() {
		assertFalse(WolfGearRules.fitsMainHand(false, false, false, false, false));
	}
}
