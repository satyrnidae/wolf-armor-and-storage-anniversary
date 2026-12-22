// Checks the item models of the quiver for clients without the mod. The tips are on their own tint layer, and the shafts
// and the fletching have no tint. The pose of each part is an Euler rotation about the offset of the part.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.QuiverParts.Style;
import org.junit.jupiter.api.Test;

class QuiverJsonTest {
	@Test
	void aQuiverWithThreeArrowsHasTheBodyTheStrapAndFiveElementsForEachArrow() {
		// The body and the strap each have an element and 6 elements for the inner sides of their faces.
		JsonArray elements = QuiverJson.model(Style.ARROW, 3).getAsJsonArray("elements");
		assertEquals(2 * 7 + 3 * 5, elements.size());
		assertEquals(2 * 7 + 5, QuiverJson.model(Style.ARROW, 1).getAsJsonArray("elements").size());
		assertEquals(2 * 7, QuiverJson.model(Style.ARROW, 0).getAsJsonArray("elements").size());
	}

	@Test
	void onlyTheTipsTakeATintAndEachElementTurnsByAnEulerRotation() {
		int tinted = 0;
		for (var element : QuiverJson.model(Style.TIPPED, 3).getAsJsonArray("elements")) {
			JsonObject e = element.getAsJsonObject();
			assertTrue(e.getAsJsonObject("rotation").has("x"));
			for (String face : e.getAsJsonObject("faces").keySet()) {
				JsonObject f = e.getAsJsonObject("faces").getAsJsonObject(face);
				boolean tip = f.get("texture").getAsString().equals("#2");
				assertEquals(tip, f.has("tintindex"));
				tinted += tip ? 1 : 0;
			}
		}
		// 3 arrows, 2 planes each, 2 faces each.
		assertEquals(12, tinted);
	}

	@Test
	void onlyATippedQuiverHasATintSourceAndItIsThePotion() {
		JsonObject tipped = QuiverJson.definition(Style.TIPPED, 2).getAsJsonObject("model");
		assertEquals("minecraft:potion", tipped.getAsJsonArray("tints").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(QuiverJson.definition(Style.ARROW, 2).getAsJsonObject("model").has("tints"));
		assertFalse(QuiverJson.definition(Style.TIPPED, 0).getAsJsonObject("model").has("tints"));
	}

	@Test
	void theModelNamesShareTheEmptyQuiver() {
		assertEquals(QuiverParts.modelName(Style.ARROW, 0), QuiverParts.modelName(Style.TIPPED, 0));
		assertEquals("wolf_quiver_tipped_2", QuiverParts.modelName(Style.TIPPED, 2));
	}
}
