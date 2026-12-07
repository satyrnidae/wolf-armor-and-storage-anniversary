// Checks that a leather stack has no dyed_color component. Vanilla dyeing counts an existing color as one mix input.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class WolfDyeTest {
	@Test
	void noTierStackCarriesADyedColorSoTheFirstDyeIsNotMixedWithBrown() {
		for (WolfTiers.Tier tier : WolfTiers.TIERS) {
			assertFalse(WolfTiers.components(tier).has("minecraft:dyed_color"), tier.id());
		}
	}
}
