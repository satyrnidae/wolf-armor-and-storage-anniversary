// Checks which container a wolf may use for itself. Only a plain chest is one.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.SimpleContainer;
import org.junit.jupiter.api.Test;

class WolfCarriedTest {
	@Test
	void plainChestIsTheInventory() {
		WolfData data = new WolfData(null);
		assertSame(data.inventory(), WolfData.carried(WolfChestKind.PLAIN, data.inventory()));
	}

	@Test
	void copperAndEnderChestsAreEmpty() {
		SimpleContainer inventory = new WolfInventory(null, WolfInventory.COPPER_SIZE);
		assertEquals(0, WolfData.carried(WolfChestKind.COPPER, inventory).getContainerSize());
		assertEquals(0, WolfData.carried(WolfChestKind.ENDER, inventory).getContainerSize());
		assertEquals(0, WolfData.carried(WolfChestKind.COPPER, inventory).getItems().size());
	}
}
