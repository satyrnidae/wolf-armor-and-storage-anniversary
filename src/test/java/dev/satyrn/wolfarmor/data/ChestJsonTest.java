// Checks the item models of the chest for a client without the mod. The boxes of the chest come from a bbmodel file, so the
// test counts them in ChestParts and pins no shape.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.ChestParts;
import org.junit.jupiter.api.Test;

class ChestJsonTest {
	@Test
	void eachPackHasTheElementsOfItsBoxes() {
		for (boolean left : new boolean[] {false, true}) {
			int elements = ChestJson.model("wolfarmor:entity/wolf/chest", left).getAsJsonArray("elements").size();
			// A box has an element, and more elements for the inner sides of its faces.
			assertTrue(elements >= ChestParts.side(left).boxes().size());
			assertEquals(0, elements % ChestParts.side(left).boxes().size());
		}
	}

	@Test
	void theDefinitionNamesTheModel() {
		assertEquals("wolfarmor:item/pack",
			ChestJson.definition("pack").getAsJsonObject("model").get("model").getAsString());
	}
}
