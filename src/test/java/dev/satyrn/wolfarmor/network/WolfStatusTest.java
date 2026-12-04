// Checks the heart rules of the wolf status. The checks cover the quarters of each heart, the sprites and the effect
// kinds.
package dev.satyrn.wolfarmor.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class WolfStatusTest {
	private static Identifier id(String path) {
		return Identifier.parse(path);
	}

	@Test
	void fortyHealthIsTenFullHearts() {
		assertEquals(10, WolfStatus.healthHearts(40.0F));
		for (int index = 0; index < 10; index++) {
			assertEquals(4, WolfStatus.quarters(40, index));
		}
		assertEquals(id("minecraft:hud/heart/full"), WolfStatus.heart("", 4));
	}

	@Test
	void thirtyNineHealthEndsWithThreeQuarters() {
		assertEquals(4, WolfStatus.quarters(39, 8));
		assertEquals(3, WolfStatus.quarters(39, 9));
		assertEquals(id("wolfarmor:hud/heart/three_quarters"), WolfStatus.heart("", 3));
	}

	@Test
	void oneHealthIsOneQuarter() {
		assertEquals(1, WolfStatus.quarters(1, 0));
		assertEquals(0, WolfStatus.quarters(1, 1));
		assertEquals(id("wolfarmor:hud/heart/one_quarter"), WolfStatus.heart("", 1));
		assertEquals(id("minecraft:hud/heart/container"), WolfStatus.heart("", 0));
	}

	@Test
	void absorptionFollowsHealth() {
		assertEquals(12, WolfStatus.totalHearts(40.0F, 6));
		String prefix = WolfStatus.absorptionPrefix(WolfStatus.Kind.NORMAL);
		assertEquals(id("minecraft:hud/heart/absorbing_full"), WolfStatus.heart(prefix, 4));
		assertEquals(id("minecraft:hud/heart/absorbing_half"), WolfStatus.heart(prefix, 2));
		assertEquals(WolfStatus.Kind.WITHERED.prefix(), WolfStatus.absorptionPrefix(WolfStatus.Kind.WITHERED));
	}

	@Test
	void effectsChooseTheKind() {
		assertEquals(WolfStatus.Kind.NORMAL, WolfStatus.kind(0));
		assertEquals(WolfStatus.Kind.WITHERED, WolfStatus.kind(WolfStatus.WITHER));
		assertEquals(WolfStatus.Kind.POISONED, WolfStatus.kind(WolfStatus.POISON | WolfStatus.WITHER));
		assertEquals(id("minecraft:hud/heart/poisoned_full"), WolfStatus.heart(WolfStatus.Kind.POISONED.prefix(), 4));
	}

	@Test
	void armorHasTenIcons() {
		var icons = WolfStatus.armorIcons(5);
		assertEquals(10, icons.size());
		assertEquals(id("minecraft:hud/armor_full"), icons.get(1));
		assertEquals(id("minecraft:hud/armor_half"), icons.get(2));
		assertEquals(id("minecraft:hud/armor_empty"), icons.get(3));
	}
}
