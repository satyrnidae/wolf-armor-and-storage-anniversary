// Checks the name that a client without the mod sees. Plain Component classes only, so no game bootstrap is needed.
package dev.satyrn.wolfarmor.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class WolfNameTest {
	private static final Component BASE = Component.literal("Cedar");

	@Test
	void emptyWhenNothingIsCarried() {
		assertTrue(WolfName.compose(BASE, false, null, null).isEmpty());
	}

	@Test
	void hungerPartEndsTheName() {
		Component name = WolfName.compose(BASE, true, Identifier.withDefaultNamespace("iron_sword"), 7).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("item/iron_sword") < text.indexOf("7x"));
		assertTrue(text.indexOf("7x") < text.indexOf("hud/food_full"));
	}

	@Test
	void hungerAloneStillChangesTheName() {
		assertTrue(WolfName.compose(BASE, false, null, 10).isPresent());
	}

	@Test
	void chestSpriteComesBeforeWeaponSprite() {
		Component name = WolfName.compose(BASE, true, Identifier.withDefaultNamespace("iron_sword"), null).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("chest_minecart") > 0);
		assertTrue(text.indexOf("chest_minecart") < text.indexOf("item/iron_sword"));
		assertTrue(text.indexOf("Cedar") < text.indexOf("chest_minecart"));
	}

	@Test
	void weaponOnlyHasNoChestSprite() {
		Component name = WolfName.compose(BASE, false, Identifier.withDefaultNamespace("iron_sword"), null).orElseThrow();
		assertTrue(!name.toString().contains("chest_minecart"));
	}

	@Test
	void spritePathUsesTheItemNamespace() {
		assertEquals("mod:item/blade", WolfName.weaponSprite(Identifier.fromNamespaceAndPath("mod", "blade")).toString());
	}
}
