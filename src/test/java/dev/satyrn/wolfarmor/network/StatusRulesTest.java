// Checks the heart rules of the wolf status. The checks cover the quarters of each heart, the sprites and the effect
// kinds.
package dev.satyrn.wolfarmor.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class StatusRulesTest {
	private static Identifier id(String path) {
		return Identifier.parse(path);
	}

	@Test
	void fortyHealthIsTenFullHearts() {
		assertEquals(10, StatusRules.healthHearts(40.0F));
		for (int index = 0; index < 10; index++) {
			assertEquals(4, StatusRules.quarters(40, index));
		}
		assertEquals(id("minecraft:hud/heart/full"), StatusRules.heart("", 4));
	}

	@Test
	void thirtyNineHealthEndsWithThreeQuarters() {
		assertEquals(4, StatusRules.quarters(39, 8));
		assertEquals(3, StatusRules.quarters(39, 9));
		assertEquals(id("wolfarmor:hud/heart/three_quarters"), StatusRules.heart("", 3));
	}

	@Test
	void oneHealthIsOneQuarter() {
		assertEquals(1, StatusRules.quarters(1, 0));
		assertEquals(0, StatusRules.quarters(1, 1));
		assertEquals(id("wolfarmor:hud/heart/one_quarter"), StatusRules.heart("", 1));
		assertEquals(id("minecraft:hud/heart/container"), StatusRules.heart("", 0));
	}

	@Test
	void absorptionFollowsHealth() {
		assertEquals(12, StatusRules.totalHearts(40.0F, 6));
		String prefix = StatusRules.absorptionPrefix(StatusRules.Kind.NORMAL);
		assertEquals(id("minecraft:hud/heart/absorbing_full"), StatusRules.heart(prefix, 4));
		assertEquals(id("minecraft:hud/heart/absorbing_half"), StatusRules.heart(prefix, 2));
		assertEquals(StatusRules.Kind.WITHERED.prefix(), StatusRules.absorptionPrefix(StatusRules.Kind.WITHERED));
	}

	@Test
	void effectsChooseTheKind() {
		assertEquals(StatusRules.Kind.NORMAL, StatusRules.kind(0));
		assertEquals(StatusRules.Kind.WITHERED, StatusRules.kind(StatusRules.WITHER));
		assertEquals(StatusRules.Kind.POISONED, StatusRules.kind(StatusRules.POISON | StatusRules.WITHER));
		assertEquals(id("minecraft:hud/heart/poisoned_full"), StatusRules.heart(StatusRules.Kind.POISONED.prefix(), 4));
	}

	@Test
	void armorHasTenIcons() {
		var icons = StatusRules.armorIcons(5);
		assertEquals(10, icons.size());
		assertEquals(id("minecraft:hud/armor_full"), icons.get(1));
		assertEquals(id("minecraft:hud/armor_half"), icons.get(2));
		assertEquals(id("minecraft:hud/armor_empty"), icons.get(3));
	}
}
