// Checks the Curse of Binding rule of wolf armor. Plain booleans, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.item.enchantment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BindingTest {
	@Test
	void aPlainStackComesOff() {
		assertTrue(ArmorEnchantments.canRemove(false, false));
	}

	@Test
	void aCursedStackStays() {
		assertFalse(ArmorEnchantments.canRemove(true, false));
	}

	@Test
	void aCreativePlayerRemovesACursedStack() {
		assertTrue(ArmorEnchantments.canRemove(true, true));
	}
}
