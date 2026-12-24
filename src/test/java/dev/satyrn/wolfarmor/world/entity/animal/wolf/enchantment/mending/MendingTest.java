// Checks the decisions of wolf mending. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import org.junit.jupiter.api.Test;

class MendingTest {
	@Test
	void usedIsFalseWhenNothingRepaired() {
		assertFalse(Mending.used(7, 7));
		assertTrue(Mending.used(7, 3));
		assertTrue(Mending.used(7, 0));
	}

	@Test
	void wantsNeedsTameAliveAwakeAndDamagedGear() {
		assertTrue(Mending.wants(true, true, false, true));
		assertFalse(Mending.wants(false, true, false, true));
		assertFalse(Mending.wants(true, false, false, true));
		assertFalse(Mending.wants(true, true, true, true));
		assertFalse(Mending.wants(true, true, false, false));
	}

	@Test
	void onlyAPlainChestCountsForRepair() {
		assertTrue(Mending.chestRepairs(true, ChestVariant.PLAIN));
		assertFalse(Mending.chestRepairs(true, ChestVariant.ENDER));
		assertFalse(Mending.chestRepairs(false, ChestVariant.PLAIN));
	}

	@Test
	void repairStepRepairsTwoDurabilityForEachPoint() {
		// An orb of 10 on a stack with 4 damage repairs 4 and uses 2 points. 8 points remain.
		Mending.Step step = Mending.repairStep(10, 4, 20);
		assertEquals(4, step.repaired());
		assertEquals(8, step.remainder());
	}

	@Test
	void repairStepUsesTheWholeOrbIfTheDamageIsLarger() {
		Mending.Step step = Mending.repairStep(3, 100, 6);
		assertEquals(6, step.repaired());
		assertEquals(0, step.remainder());
	}

	@Test
	void repairStepOfUndamagedStackKeepsTheAmount() {
		Mending.Step step = Mending.repairStep(5, 0, 10);
		assertEquals(0, step.repaired());
		assertEquals(5, step.remainder());
	}

	@Test
	void restRoutesToTheOnlineOwnerElseToNewOrbs() {
		assertEquals(Mending.Rest.NONE, Mending.route(0, true));
		assertEquals(Mending.Rest.OWNER, Mending.route(8, true));
		assertEquals(Mending.Rest.ORBS, Mending.route(8, false));
	}
}
