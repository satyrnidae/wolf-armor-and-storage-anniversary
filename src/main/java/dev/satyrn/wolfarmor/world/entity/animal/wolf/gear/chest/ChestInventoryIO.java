// Saves and loads the state of a wolf in its save data. The code keeps slot numbers, so empty slots stay empty. A wolf
// from the datapack prototype has no "wolfarmor" compound. Its chest is in data.wolfarmor.inventory, in the item format
// of a chest minecart. The code reads that list once. Slots 0 to 8 go to the inventory, the rest go to the overflow.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ChestInventoryIO {
	/** Key of the compound in the wolf save data. */
	public static final String KEY = "wolfarmor";
	private static final String CHEST = "chest";
	private static final String SIZE = "size";

	private ChestInventoryIO() {
	}

	public static void save(ValueOutput output, WolfData data) {
		ValueOutput child = output.child(KEY);
		child.putBoolean(CHEST, data.hasChest());
		child.store("chest_item", ItemStack.OPTIONAL_CODEC, data.chestItem());
		child.putInt(SIZE, data.inventory().getContainerSize());
		ContainerHelper.saveAllItems(child, data.inventory().getItems(), true);
		data.hunger.save(child.child("hunger"));
		child.putBoolean("swapped", data.swapped);
		child.store("stash", ItemStack.OPTIONAL_CODEC, data.stash);
		child.putString("personality", data.personality.id());
	}

	public static void load(ValueInput input, WolfData data) {
		data.clearOverflow();
		if (input.child(KEY).isPresent()) {
			ValueInput child = input.childOrEmpty(KEY);
			data.setChestItem(child.read("chest_item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
			// A save of an old wolf has no size. It has 12 slots. The chest item sets the least size.
			int least = data.chestItem().isEmpty() ? ChestInventory.SIZE : ChestInventory.sizeOf(ChestVariant.of(data));
			data.resizeInventory(Mth.clamp(Math.max(child.getIntOr(SIZE, ChestInventory.SIZE), least), 1,
				ChestInventory.MAX_SIZE));
			data.inventory().getItems().clear();
			data.clearOverflow();
			data.setChest(child.getBooleanOr(CHEST, false));
			ContainerHelper.loadAllItems(child, data.inventory().getItems());
			data.hunger.load(child.childOrEmpty("hunger"));
			data.swapped = child.getBooleanOr("swapped", false);
			data.stash = child.read("stash", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
			data.personality = Personality.byId(child.getStringOr("personality", ""));
			return;
		}
		data.resizeInventory(ChestInventory.SIZE);
		data.inventory().getItems().clear();
		data.clearOverflow();
		data.personality = Personality.NORMAL;
		data.setChest(false);
		data.setChestItem(ItemStack.EMPTY);
		List<ItemStackWithSlot> legacy = readLegacy(input);
		if (legacy == null) {
			return;
		}
		data.setChest(true);
		for (ItemStackWithSlot entry : legacy) {
			if (entry.isValidInContainer(ChestInventory.SIZE)) {
				data.inventory().getItems().set(entry.slot(), entry.stack());
			} else if (!entry.stack().isEmpty()) {
				data.addOverflow(entry.stack());
			}
		}
	}

	/** The old chest list, or null if the wolf never had one. An empty list is a chest with nothing in it. */
	private static List<ItemStackWithSlot> readLegacy(ValueInput input) {
		return input.child("data")
			.flatMap(data -> data.child("wolfarmor"))
			.flatMap(mod -> mod.list("inventory", ItemStackWithSlot.CODEC))
			.map(list -> list.stream().toList())
			.orElse(null);
	}
}
