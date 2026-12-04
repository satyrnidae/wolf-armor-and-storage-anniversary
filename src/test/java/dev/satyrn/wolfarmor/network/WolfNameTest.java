// Checks the name that a client without the mod sees. Plain Component classes only, so the test needs no game
// bootstrap.
package dev.satyrn.wolfarmor.network;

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
		Component name = WolfName.compose(BASE, true, Identifier.withDefaultNamespace("iron_sword"), null, hunger(7)).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("item/iron_sword") < text.indexOf("hud/food_full"));
		assertTrue(text.indexOf("hud/food_full") < text.indexOf("x7"));
	}

	private static Component hunger(int level) {
		return WolfName.status(null, null, level, WolfStatus.Kind.NORMAL);
	}

	@Test
	void statusHasArmorHeartsAndFoodInOrder() {
		String text = WolfName.status(5, 10, 7, WolfStatus.Kind.NORMAL).toString();
		assertTrue(text.indexOf("armor_full") < text.indexOf("x5"));
		assertTrue(text.indexOf("x5") < text.indexOf("hud/heart/full"));
		assertTrue(text.indexOf("x10") < text.indexOf("food_full"));
		assertTrue(text.indexOf("food_full") < text.indexOf("x7"));
	}

	@Test
	void statusIsNullWithoutValues() {
		assertEquals(null, WolfName.status(null, null, null, WolfStatus.Kind.NORMAL));
	}

	@Test
	void noNameShowsNoBase() {
		String text = WolfName.compose(null, false, null, null, hunger(3)).orElseThrow().toString();
		assertTrue(!text.contains("Cedar") && text.contains("x3"));
	}

	@Test
	void hungerAloneStillChangesTheName() {
		assertTrue(WolfName.compose(BASE, false, null, null, hunger(10)).isPresent());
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
			Identifier.withDefaultNamespace("shield"), hunger(5)).orElseThrow();
		String text = name.toString();
		assertTrue(text.indexOf("item/iron_sword") < text.indexOf("item/shield"));
		assertTrue(text.indexOf("item/shield") < text.indexOf("x5"));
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
