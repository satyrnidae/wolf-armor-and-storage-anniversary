// Checks which container a wolf may use for itself. Only a plain chest is one.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestInventory;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestKind;
import net.minecraft.world.SimpleContainer;
import org.junit.jupiter.api.Test;

class CarriedTest {
	@Test
	void plainChestIsTheInventory() {
		WolfData data = new WolfData(null);
		assertSame(data.inventory(), WolfData.carried(ChestKind.PLAIN, data.inventory()));
	}

	@Test
	void copperAndEnderChestsAreEmpty() {
		SimpleContainer inventory = new ChestInventory(null, ChestInventory.COPPER_SIZE);
		assertEquals(0, WolfData.carried(ChestKind.COPPER, inventory).getContainerSize());
		assertEquals(0, WolfData.carried(ChestKind.ENDER, inventory).getContainerSize());
		assertEquals(0, WolfData.carried(ChestKind.COPPER, inventory).getItems().size());
	}
}
