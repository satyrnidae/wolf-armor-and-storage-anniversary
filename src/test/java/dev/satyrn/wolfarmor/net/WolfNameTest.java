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
		assertTrue(WolfName.compose(BASE, false, null, null, null).isEmpty());
	}

	@Test
	void hungerPartEndsTheName() {
		Component name = WolfName.compose(BASE, true, Identifier.withDefaultNamespace("iron_sword"), null, 7).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("item/iron_sword") < text.indexOf("7x"));
		assertTrue(text.indexOf("7x") < text.indexOf("hud/food_full"));
	}

	@Test
	void foodBarHasTenDrumsticksInSteps() {
		String text = WolfName.foodBar(7).toString();
		assertEquals(3, text.split("food_full", -1).length - 1);
		assertEquals(1, text.split("food_half", -1).length - 1);
		assertEquals(6, text.split("food_empty", -1).length - 1);
	}

	@Test
	void hungerAloneStillChangesTheName() {
		assertTrue(WolfName.compose(BASE, false, null, null, 10).isPresent());
	}

	@Test
	void chestSpriteComesBeforeWeaponSprite() {
		Component name = WolfName.compose(BASE, true, Identifier.withDefaultNamespace("iron_sword"), null, null).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("chest_minecart") > 0);
		assertTrue(text.indexOf("chest_minecart") < text.indexOf("item/iron_sword"));
		assertTrue(text.indexOf("Cedar") < text.indexOf("chest_minecart"));
	}

	@Test
	void offhandSpriteComesAfterWeaponSprite() {
		Component name = WolfName.compose(BASE, false, Identifier.withDefaultNamespace("iron_sword"),
			Identifier.withDefaultNamespace("shield"), 5).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("item/iron_sword") < text.indexOf("item/shield"));
		assertTrue(text.indexOf("item/shield") < text.indexOf("5x"));
	}

	@Test
	void shieldUsesTheResistanceSprite() {
		String text = WolfName.compose(BASE, false, null, WolfName.SHIELD, null).orElseThrow().toString();
		assertTrue(text.contains("mob_effect/resistance"));
		assertTrue(!text.contains("item/shield"));
	}

	@Test
	void offhandAloneChangesTheName() {
		assertTrue(WolfName.compose(BASE, false, null, Identifier.withDefaultNamespace("totem_of_undying"), null)
			.isPresent());
	}

	@Test
	void weaponOnlyHasNoChestSprite() {
		Component name = WolfName.compose(BASE, false, Identifier.withDefaultNamespace("iron_sword"), null, null).orElseThrow();
		assertTrue(!name.toString().contains("chest_minecart"));
	}

	@Test
	void spritePathUsesTheItemNamespace() {
		assertEquals("mod:item/blade", WolfName.weaponSprite(Identifier.fromNamespaceAndPath("mod", "blade")).toString());
	}
}
