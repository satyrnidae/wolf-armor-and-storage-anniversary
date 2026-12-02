// Saves and loads a wolf inventory in the save data of the wolf. Slot numbers are kept, so empty slots stay empty.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class WolfInventoryIO {
	/** Key of the compound in the wolf save data. */
	public static final String KEY = "wolfarmor";

	private WolfInventoryIO() {
	}

	public static void save(ValueOutput output, WolfInventory inventory) {
		ContainerHelper.saveAllItems(output.child(KEY), inventory.getItems(), true);
	}

	public static void load(ValueInput input, WolfInventory inventory) {
		inventory.getItems().clear();
		ContainerHelper.loadAllItems(input.childOrEmpty(KEY), inventory.getItems());
	}
}
