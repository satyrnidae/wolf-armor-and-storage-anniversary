// The layout of the plain wolf menu, a generic_9x3 menu for a client without the mod. The class maps a slot index to
// the cell of that slot. Slot index is row * 9 + column. Column 0 has the 3 gear slots, columns 4 to 7 are the chest
// area and slot 26 is the chest indicator. Columns 1 to 3 of the first 3 rows are the bordered portrait panel. All
// other slots are blank. The menu of an ender chest wolf or a copper chest wolf has 3 more rows of storage slots.
// The class has no game state.
package dev.satyrn.wolfarmor.world.inventory;

import java.util.List;
import java.util.stream.Stream;

public final class PlainLayout {
	public static final int SLOTS = 27;
	/** The slots of the menu of an ender chest wolf, a generic_9x6 menu. Slots 27 to 53 are the ender inventory. */
	public static final int SLOTS_ENDER = 54;
	public static final int INDICATOR_SLOT = 26;
	/** The number of chest slots. They match the 12 slots of the wolf inventory. */
	public static final int CHEST_SLOTS = 12;

	private static final int CHEST_FIRST_COLUMN = 4;
	private static final int CHEST_COLUMNS = 4;
	/** The wolf portrait panel is 3 by 3 tiles, in columns 1 to 3 of the first 3 rows. */
	private static final int PORTRAIT_FIRST_COLUMN = 1;
	private static final int PORTRAIT_COLUMNS = 3;

	/** The textures of the placeholders, in assets/wolfarmor/textures/item/gui/container/slot. */
	public static final List<String> TEXTURES = List.of("blank", "upper_left_blank", "upper_blank", "upper_right_blank",
		"left_blank", "right_blank", "lower_left_blank", "lower_blank", "lower_right_blank");

	public enum Kind {
		/** A gear slot. The index is 0 body armor, 1 main hand or 2 off hand. */
		GEAR,
		/** The slot for the chest item of the wolf. */
		INDICATOR,
		/** A chest slot. It shows a panel placeholder while the wolf has no chest. */
		CHEST,
		/** A slot that is always a placeholder. */
		BLANK,
		/** A storage slot, in the 3 last rows of the large menu of 54 slots. The index is the slot minus 27. */
		ENDER
	}

	/** One slot. The index is the gear or chest index, or -1. The texture is the placeholder texture, or null. */
	public record Cell(Kind kind, int index, String texture) {
	}

	private static final Cell[] CELLS = Stream.iterate(0, slot -> slot + 1).limit(SLOTS_ENDER)
		.map(PlainLayout::build).toArray(Cell[]::new);

	private PlainLayout() {
	}

	public static Cell cell(int slot) {
		return CELLS[slot];
	}

	private static Cell build(int slot) {
		if (slot >= SLOTS) {
			return new Cell(Kind.ENDER, slot - SLOTS, null);
		}
		int row = slot / 9;
		int column = slot % 9;
		if (column == 0) {
			return new Cell(Kind.GEAR, row, null);
		}
		if (slot == INDICATOR_SLOT) {
			return new Cell(Kind.INDICATOR, -1, null);
		}
		if (column >= CHEST_FIRST_COLUMN && column < CHEST_FIRST_COLUMN + CHEST_COLUMNS) {
			int chestColumn = column - CHEST_FIRST_COLUMN;
			return new Cell(Kind.CHEST, row * CHEST_COLUMNS + chestColumn,
				panelTexture(row, chestColumn, CHEST_COLUMNS));
		}
		if (column >= PORTRAIT_FIRST_COLUMN && column < PORTRAIT_FIRST_COLUMN + PORTRAIT_COLUMNS) {
			// The tiles of the panel where the wolf portrait is in the screen of a client with the mod.
			return new Cell(Kind.BLANK, -1, panelTexture(row, column - PORTRAIT_FIRST_COLUMN, PORTRAIT_COLUMNS));
		}
		return new Cell(Kind.BLANK, -1, "blank");
	}

	/** The texture of a panel tile. The edge tiles have the border, the other tiles are plain. */
	private static String panelTexture(int row, int panelColumn, int columns) {
		StringBuilder name = new StringBuilder();
		if (row == 0) {
			name.append("upper_");
		} else if (row == 2) {
			name.append("lower_");
		}
		if (panelColumn == 0) {
			name.append("left_");
		} else if (panelColumn == columns - 1) {
			name.append("right_");
		}
		return name.append("blank").toString();
	}
}
