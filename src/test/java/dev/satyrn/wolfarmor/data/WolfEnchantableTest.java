// Checks the enchantable component of the tier stacks and the enchantment tag. Gson only, so no bootstrap is needed.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WolfEnchantableTest {
	private static final Map<String, Integer> VALUES = Map.of("leather", 15, "copper", 8, "chainmail", 12, "iron", 9,
		"golden", 25, "diamond", 10, "netherite", 15);

	@Test
	void everyTierStackIsEnchantableWithTheMaterialValue() {
		for (WolfTiers.Tier tier : WolfTiers.TIERS) {
			var component = WolfTiers.components(tier).getAsJsonObject("minecraft:enchantable");
			assertEquals(VALUES.get(tier.id()), component.get("value").getAsInt(), tier.id());
		}
	}

	@Test
	void tagListsTheArmorEnchantmentsOnly() {
		List<String> values = new ArrayList<>();
		try {
			JsonObject tag = JsonParser.parseString(Files.readString(
				Path.of("src/generated/resources/data/wolfarmor/tags/enchantment/wolf_armor.json"))).getAsJsonObject();
			tag.getAsJsonArray("values").forEach(e -> values.add(e.getAsString()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		for (String id : List.of("protection", "fire_protection", "blast_protection", "projectile_protection",
			"feather_falling", "thorns", "respiration", "depth_strider", "frost_walker", "soul_speed", "unbreaking",
			"mending", "vanishing_curse", "binding_curse")) {
			assertTrue(values.contains("minecraft:" + id), id);
		}
		for (String id : List.of("aqua_affinity", "swift_sneak", "sharpness", "knockback", "sweeping_edge")) {
			assertFalse(values.contains("minecraft:" + id), id);
		}
	}
}
