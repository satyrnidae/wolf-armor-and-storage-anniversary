// Checks the slot map of the plain wolf menu. The class has no game state, so the test needs no bootstrap.
package dev.satyrn.wolfarmor.world.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Cell;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout.Kind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlainLayoutTest {
	@Test
	void gearIsColumnZero() {
		assertEquals(new Cell(Kind.GEAR, 0, null), PlainLayout.cell(0));
		assertEquals(new Cell(Kind.GEAR, 1, null), PlainLayout.cell(9));
		assertEquals(new Cell(Kind.GEAR, 2, null), PlainLayout.cell(18));
	}

	@Test
	void indicatorIsLastSlot() {
		assertEquals(Kind.INDICATOR, PlainLayout.cell(26).kind());
	}

	@Test
	void chestAreaCoversTwelveIndexesInOrder() {
		List<Integer> indexes = new ArrayList<>();
		for (int slot = 0; slot < PlainLayout.SLOTS; slot++) {
			if (PlainLayout.cell(slot).kind() == Kind.CHEST) {
				indexes.add(PlainLayout.cell(slot).index());
			}
		}
		assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), indexes);
		assertEquals(0, PlainLayout.cell(4).index());
		assertEquals(4, PlainLayout.cell(13).index());
		assertEquals(11, PlainLayout.cell(25).index());
	}

	@Test
	void panelTexturesFollowTheBorder() {
		assertEquals("upper_left_blank", PlainLayout.cell(4).texture());
		assertEquals("upper_blank", PlainLayout.cell(5).texture());
		assertEquals("upper_blank", PlainLayout.cell(6).texture());
		assertEquals("upper_right_blank", PlainLayout.cell(7).texture());
		assertEquals("left_blank", PlainLayout.cell(13).texture());
		assertEquals("blank", PlainLayout.cell(14).texture());
		assertEquals("blank", PlainLayout.cell(15).texture());
		assertEquals("right_blank", PlainLayout.cell(16).texture());
		assertEquals("lower_left_blank", PlainLayout.cell(22).texture());
		assertEquals("lower_blank", PlainLayout.cell(23).texture());
		assertEquals("lower_blank", PlainLayout.cell(24).texture());
		assertEquals("lower_right_blank", PlainLayout.cell(25).texture());
	}

	@Test
	void portraitPanelFollowsTheBorder() {
		String[][] expected = {
			{"upper_left_blank", "upper_blank", "upper_right_blank"},
			{"left_blank", "blank", "right_blank"},
			{"lower_left_blank", "lower_blank", "lower_right_blank"}};
		for (int row = 0; row < 3; row++) {
			for (int column = 1; column <= 3; column++) {
				assertEquals(new Cell(Kind.BLANK, -1, expected[row][column - 1]), PlainLayout.cell(row * 9 + column),
					"slot " + (row * 9 + column));
			}
		}
	}

	@Test
	void everyOtherSlotIsBlank() {
		for (int slot : new int[] {8, 17}) {
			assertEquals(new Cell(Kind.BLANK, -1, "blank"), PlainLayout.cell(slot), "slot " + slot);
		}
	}

	@Test
	void everyTextureIsListed() {
		for (int slot = 0; slot < PlainLayout.SLOTS; slot++) {
			String texture = PlainLayout.cell(slot).texture();
			assertTrue(texture == null || PlainLayout.TEXTURES.contains(texture), "slot " + slot);
		}
	}

	@Test
	void enderLayoutHasFiftyFourCells() {
		assertEquals(54, PlainLayout.SLOTS_ENDER);
		assertEquals(27, PlainLayout.SLOTS);
	}

	@Test
	void lastThreeRowsAreEnderCells() {
		for (int slot = 27; slot < PlainLayout.SLOTS_ENDER; slot++) {
			assertEquals(new Cell(Kind.ENDER, slot - 27, null), PlainLayout.cell(slot), "slot " + slot);
		}
	}
}
