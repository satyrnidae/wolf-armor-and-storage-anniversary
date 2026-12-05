// Checks the decisions of wolf mending. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfXpTest {
	@Test
	void usedIsFalseWhenNothingRepaired() {
		assertFalse(WolfXp.used(7, 7));
		assertTrue(WolfXp.used(7, 3));
		assertTrue(WolfXp.used(7, 0));
	}

	@Test
	void wantsNeedsTameAliveAwakeAndDamagedGear() {
		assertTrue(WolfXp.wants(true, true, false, true));
		assertFalse(WolfXp.wants(false, true, false, true));
		assertFalse(WolfXp.wants(true, false, false, true));
		assertFalse(WolfXp.wants(true, true, true, true));
		assertFalse(WolfXp.wants(true, true, false, false));
	}

	@Test
	void onlyAPlainChestCountsForRepair() {
		assertTrue(WolfXp.chestRepairs(true, WolfChestKind.PLAIN));
		assertFalse(WolfXp.chestRepairs(true, WolfChestKind.ENDER));
		assertFalse(WolfXp.chestRepairs(false, WolfChestKind.PLAIN));
	}

	@Test
	void repairStepRepairsTwoDurabilityForEachPoint() {
		// An orb of 10 on a stack with 4 damage repairs 4 and uses 2 points. 8 points remain.
		WolfXp.Step step = WolfXp.repairStep(10, 4, 20);
		assertEquals(4, step.repaired());
		assertEquals(8, step.remainder());
	}

	@Test
	void repairStepUsesTheWholeOrbIfTheDamageIsLarger() {
		WolfXp.Step step = WolfXp.repairStep(3, 100, 6);
		assertEquals(6, step.repaired());
		assertEquals(0, step.remainder());
	}

	@Test
	void repairStepOfUndamagedStackKeepsTheAmount() {
		WolfXp.Step step = WolfXp.repairStep(5, 0, 10);
		assertEquals(0, step.repaired());
		assertEquals(5, step.remainder());
	}

	@Test
	void restRoutesToTheOnlineOwnerElseToNewOrbs() {
		assertEquals(WolfXp.Rest.NONE, WolfXp.route(0, true));
		assertEquals(WolfXp.Rest.OWNER, WolfXp.route(8, true));
		assertEquals(WolfXp.Rest.ORBS, WolfXp.route(8, false));
	}
}
