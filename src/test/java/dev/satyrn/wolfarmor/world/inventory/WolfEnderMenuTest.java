// Checks the slot order of the ender menu. The numbers are in the packets, so the client and the server must agree.
package dev.satyrn.wolfarmor.world.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WolfEnderMenuTest {
	@Test
	void enderSlotsComeFirst() {
		assertEquals(27, WolfEnderMenu.ENDER_SLOTS);
		assertEquals(27, WolfEnderMenu.PLAYER_START);
	}

	@Test
	void playerInventoryHasThirtySixSlots() {
		assertEquals(63, WolfEnderMenu.GEAR_START);
	}

	@Test
	void threeGearSlotsEndTheMenu() {
		assertEquals(66, WolfEnderMenu.GEAR_END);
	}
}
