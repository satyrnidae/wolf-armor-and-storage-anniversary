// Checks the allow list of the wolf armor enchantments. Plain objects, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.item.enchantment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ArmorEnchantmentsTest {
	@AfterEach
	void clear() {
		ArmorEnchantments.reload(List.of());
	}

	@Test
	void acceptsEveryListedEnchantment() {
		List<String> tag = List.of("protection", "fire_protection", "blast_protection", "projectile_protection",
			"feather_falling", "thorns", "respiration", "depth_strider", "frost_walker", "soul_speed", "unbreaking",
			"mending", "vanishing_curse", "binding_curse");
		ArmorEnchantments.reload(tag);
		for (String id : tag) {
			assertTrue(ArmorEnchantments.accepts(id), id);
		}
	}

	@Test
	void refusesAnEnchantmentOutsideTheTag() {
		ArmorEnchantments.reload(List.of("protection"));
		assertFalse(ArmorEnchantments.accepts("sharpness"));
	}

	@Test
	void anEmptySetRefusesAll() {
		ArmorEnchantments.reload(List.of());
		assertFalse(ArmorEnchantments.accepts("protection"));
	}

	@Test
	void reloadReplacesTheSet() {
		ArmorEnchantments.reload(List.of("protection"));
		ArmorEnchantments.reload(List.of("thorns"));
		assertFalse(ArmorEnchantments.accepts("protection"));
		assertTrue(ArmorEnchantments.accepts("thorns"));
	}
}
