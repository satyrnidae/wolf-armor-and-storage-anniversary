// Checks that the chest item decides the chest kind.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WolfChestKindTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void emptyItemIsPlain() {
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(ItemStack.EMPTY));
	}

	@Test
	void chestAndTrappedChestArePlain() {
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(Items.CHEST));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.of(Items.TRAPPED_CHEST));
	}

	@Test
	void enderChestIsEnder() {
		assertEquals(WolfChestKind.ENDER, WolfChestKind.of(Items.ENDER_CHEST));
	}

	@Test
	void codeRoundTrips() {
		assertEquals(WolfChestKind.ENDER, WolfChestKind.fromCode(WolfChestKind.ENDER.code()));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.fromCode(WolfChestKind.PLAIN.code()));
		assertEquals(WolfChestKind.PLAIN, WolfChestKind.fromCode(9));
	}
}
