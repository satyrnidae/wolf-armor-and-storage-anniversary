// Checks the JSON of the placeholder models and item definitions. Gson only, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.provider.client.WolfSlotPlaceholderProvider;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PlaceholderJsonTest {
	@Test
	void modelFillsTheSlot() {
		JsonObject model = WolfSlotPlaceholderProvider.placeholderModel("blank");
		assertEquals("front", model.get("gui_light").getAsString());
		assertEquals(1.125, model.getAsJsonObject("display").getAsJsonObject("gui").getAsJsonArray("scale").get(0)
			.getAsDouble());
		assertTrue(model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces").has("south"));
		assertEquals("wolfarmor:item/gui/container/slot/blank", model.getAsJsonObject("textures").get("0").getAsString());
	}

	@Test
	void definitionDrawsOutsideTheItemArea() {
		JsonObject definition = WolfSlotPlaceholderProvider.placeholderDefinition("lower_blank");
		assertTrue(definition.get("oversized_in_gui").getAsBoolean());
		assertEquals("wolfarmor:item/gui/container/slot/lower_blank",
			definition.getAsJsonObject("model").get("model").getAsString());
	}

	@Test
	void everyListedTextureHasAFile() {
		Path folder = Path.of("src/main/resources/assets/wolfarmor/textures/item/gui/container/slot");
		for (String texture : PlainLayout.TEXTURES) {
			assertTrue(Files.exists(folder.resolve(texture + ".png")), texture);
		}
	}
}
