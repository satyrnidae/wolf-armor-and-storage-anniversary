// Checks that a leather stack has no dyed_color component. Vanilla dyeing counts an existing color as one mix input.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class DyeTest {
	@Test
	void noTierStackCarriesADyedColorSoTheFirstDyeIsNotMixedWithBrown() {
		for (ArmorTiers.Tier tier : ArmorTiers.TIERS) {
			assertFalse(ArmorTiers.components(tier).has("minecraft:dyed_color"), tier.id());
		}
	}
}
