// Checks the main hand rules of the Mangudai weapon and the back placement of main hand items. Plain logic, so the test
// needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import org.junit.jupiter.api.Test;

class MangudaiMainHandTest {
	@Test
	void anEnchantedMainHandItemGivesItsKind() {
		assertEquals(MangudaiKind.BOW, Mangudai.sourceKind(MangudaiKind.BOW, true, false));
		assertEquals(MangudaiKind.TRIDENT, Mangudai.sourceKind(MangudaiKind.TRIDENT, true, false));
	}

	@Test
	void anItemWithoutTheEnchantmentGivesNoRider() {
		assertEquals(MangudaiKind.NONE, Mangudai.sourceKind(MangudaiKind.BOW, false, false));
	}

	@Test
	void theRiderIsAwayWhileAMealHoldsTheWeaponInTheStash() {
		assertEquals(MangudaiKind.NONE, Mangudai.sourceKind(MangudaiKind.CROSSBOW, true, true));
	}

	@Test
	void aBowOrCrossbowInTheMainHandAlwaysLiesOnTheBack() {
		assertTrue(DisplayItems.mainHandOnBack(true, false, false));
		assertTrue(DisplayItems.mainHandOnBack(true, false, true));
	}

	@Test
	void aSpearOrTridentLiesOnTheBackOnlyWithTheEnchantment() {
		assertTrue(DisplayItems.mainHandOnBack(false, true, true));
		assertFalse(DisplayItems.mainHandOnBack(false, true, false));
	}

	@Test
	void anyOtherMainHandItemStaysInTheMouth() {
		assertFalse(DisplayItems.mainHandOnBack(false, false, false));
		assertFalse(DisplayItems.mainHandOnBack(false, false, true));
	}
}
