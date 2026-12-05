// Checks the allow list of the wolf armor enchantments. Plain objects, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.item.enchantment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WolfEnchantmentsTest {
	@AfterEach
	void clear() {
		WolfEnchantments.reload(List.of());
	}

	@Test
	void acceptsEveryListedEnchantment() {
		List<String> tag = List.of("protection", "fire_protection", "blast_protection", "projectile_protection",
			"feather_falling", "thorns", "respiration", "depth_strider", "frost_walker", "soul_speed", "unbreaking",
			"mending", "vanishing_curse", "binding_curse");
		WolfEnchantments.reload(tag);
		for (String id : tag) {
			assertTrue(WolfEnchantments.accepts(id), id);
		}
	}

	@Test
	void refusesAnEnchantmentOutsideTheTag() {
		WolfEnchantments.reload(List.of("protection"));
		assertFalse(WolfEnchantments.accepts("sharpness"));
	}

	@Test
	void anEmptySetRefusesAll() {
		WolfEnchantments.reload(List.of());
		assertFalse(WolfEnchantments.accepts("protection"));
	}

	@Test
	void reloadReplacesTheSet() {
		WolfEnchantments.reload(List.of("protection"));
		WolfEnchantments.reload(List.of("thorns"));
		assertFalse(WolfEnchantments.accepts("protection"));
		assertTrue(WolfEnchantments.accepts("thorns"));
	}
}
