// Checks when a sneaking use of a wolf opens the menu. A wolf armor stack that the wolf can wear goes to vanilla, so
// that the server and the client both equip it. Otherwise the client shows the armor and the server has none.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfSneakUseTest {
	@Test
	void sneakingWithEquippableArmorLeavesTheUseToVanilla() {
		assertFalse(WolfActions.opensMenu(true, false, true));
	}

	@Test
	void sneakingWithArmorThatDoesNotFitOpensTheMenu() {
		assertTrue(WolfActions.opensMenu(true, false, false));
	}

	@Test
	void sneakingWithFoodDoesNotOpenTheMenu() {
		assertFalse(WolfActions.opensMenu(true, true, false));
	}

	@Test
	void notSneakingDoesNotOpenTheMenu() {
		assertFalse(WolfActions.opensMenu(false, false, false));
	}
}
