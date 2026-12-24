// Checks the size of the chest container per variant, and that the save format keeps old 12 slot saves loadable.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.Test;

class InventorySizeTest {
	@Test
	void sizeDependsOnKind() {
		assertEquals(12, ChestInventory.sizeOf(ChestVariant.PLAIN));
		assertEquals(27, ChestInventory.sizeOf(ChestVariant.COPPER));
	}

	@Test
	void newDataHasPlainSize() {
		assertEquals(12, new WolfData(null).inventory().getContainerSize());
	}

	@Test
	void resizeReplacesTheContainer() {
		WolfData data = new WolfData(null);
		ChestInventory before = data.inventory();
		data.resizeInventory(27);
		assertEquals(27, data.inventory().getContainerSize());
		assertTrue(before != data.inventory());
		data.resizeInventory(27);
		assertEquals(27, data.inventory().getContainerSize());
	}

	@Test
	void saveWritesTheSizeAndLoadReadsIt() {
		WolfData saved = new WolfData(null);
		saved.resizeInventory(27);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, RegistryAccess.EMPTY);
		ChestInventoryIO.save(output, saved);
		CompoundTag tag = output.buildResult();
		assertEquals(27, tag.getCompoundOrEmpty(ChestInventoryIO.KEY).getIntOr("size", -1));

		WolfData loaded = new WolfData(null);
		ChestInventoryIO.load(TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag), loaded);
		assertEquals(27, loaded.inventory().getContainerSize());
	}

	@Test
	void oldSaveWithoutSizeLoadsAsTwelveSlots() {
		CompoundTag tag = new CompoundTag();
		CompoundTag mod = new CompoundTag();
		mod.putBoolean("chest", true);
		tag.put(ChestInventoryIO.KEY, mod);
		WolfData loaded = new WolfData(null);
		loaded.resizeInventory(27);
		ChestInventoryIO.load(TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag), loaded);
		assertEquals(12, loaded.inventory().getContainerSize());
		assertTrue(loaded.chestItem().isEmpty());
	}

	@Test
	void sizeAboveTheMaximumIsClamped() {
		CompoundTag tag = new CompoundTag();
		CompoundTag mod = new CompoundTag();
		mod.putInt("size", 90);
		tag.put(ChestInventoryIO.KEY, mod);
		WolfData loaded = new WolfData(null);
		ChestInventoryIO.load(TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag), loaded);
		assertEquals(27, loaded.inventory().getContainerSize());
	}
}
