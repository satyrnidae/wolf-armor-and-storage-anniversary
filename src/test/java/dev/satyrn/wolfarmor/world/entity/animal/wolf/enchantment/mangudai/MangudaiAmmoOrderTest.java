// Checks the ammo order of the Mangudai rider. Plain logic on strings, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class MangudaiAmmoOrderTest {
	private static final Predicate<String> BOW = "arrow"::equals;
	private static final Predicate<String> CROSSBOW = s -> s.equals("arrow") || s.equals("rocket");

	@Test
	void theOffHandComesFirst() {
		assertEquals(new MangudaiAmmo.Location(true, 0), MangudaiAmmo.locate("arrow", List.of("arrow"), BOW));
	}

	@Test
	void theFirstFittingChestStackComesNext() {
		assertEquals(new MangudaiAmmo.Location(false, 2),
			MangudaiAmmo.locate("", List.of("", "rocket", "arrow"), BOW));
	}

	@Test
	void aBowDoesNotTakeAnOffHandRocket() {
		assertEquals(new MangudaiAmmo.Location(false, 0), MangudaiAmmo.locate("rocket", List.of("arrow"), BOW));
		assertNull(MangudaiAmmo.locate("rocket", List.of(), BOW));
	}

	@Test
	void aCrossbowTakesAnOffHandRocket() {
		assertEquals(new MangudaiAmmo.Location(true, 0), MangudaiAmmo.locate("rocket", List.of("arrow"), CROSSBOW));
	}

	@Test
	void aWolfWithoutAChestUsesTheOffHandOnly() {
		assertEquals(new MangudaiAmmo.Location(true, 0), MangudaiAmmo.locate("arrow", List.of(), BOW));
		assertNull(MangudaiAmmo.locate("", List.of(), BOW));
	}
}
