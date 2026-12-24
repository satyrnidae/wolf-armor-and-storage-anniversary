// Checks the main hand rule of the wolf. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GearRulesTest {
	@Test
	void anItemOfTheTagFits() {
		assertTrue(GearRules.fitsMainHand(false, true));
	}

	@Test
	void aLauncherAlwaysFits() {
		// A bow or a crossbow is the weapon of the Mangudai rider, with or without a tag entry.
		assertTrue(GearRules.fitsMainHand(true, true));
		assertTrue(GearRules.fitsMainHand(true, false));
	}

	@Test
	void anItemOutsideTheTagDoesNotFit() {
		// A pickaxe, a shovel, a hoe and a mace carry the weapon component, but they are not in the tag.
		assertFalse(GearRules.fitsMainHand(false, false));
	}

	@Test
	void anItemOfTheOffHandTagFits() {
		assertTrue(GearRules.fitsOffhand(false, true, false));
	}

	@Test
	void anItemWithTheShieldOrTotemRuleStillFits() {
		// A modded shield or totem that no tag lists keeps its place.
		assertTrue(GearRules.fitsOffhand(false, false, true));
	}

	@Test
	void aLauncherNeverFitsTheOffHand() {
		assertFalse(GearRules.fitsOffhand(true, true, true));
	}

	@Test
	void otherItemsDoNotFitTheOffHand() {
		assertFalse(GearRules.fitsOffhand(false, false, false));
	}

	@Test
	void anAmmoItemFitsTheOffHand() {
		assertTrue(GearRules.fitsOffhand(false, false, false, true));
	}

	@Test
	void aLauncherNeverFitsTheOffHandEvenWithTheAmmoTag() {
		assertFalse(GearRules.fitsOffhand(true, false, false, true));
	}

	@Test
	void theOffHandHoldsAFullStackOfAmmoAndOneOfOtherItems() {
		assertEquals(64, GearRules.offhandLimit(true, 64));
		assertEquals(16, GearRules.offhandLimit(true, 16));
		assertEquals(1, GearRules.offhandLimit(false, 64));
	}
}
