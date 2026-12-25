// Checks the item models of the quiver for clients without the mod. The tips are on their own tint layer, and the shafts
// and the fletching have no tint. The pose of each part is an Euler rotation about the offset of the part.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.QuiverParts.Style;
import org.junit.jupiter.api.Test;

class QuiverJsonTest {
	/** A box has an element and 6 elements for the inner sides of its faces. A plane has 1 element. */
	private static int elements(int arrows) {
		return QuiverParts.ALL.stream().mapToInt(p -> p.group().isEmpty() ? 7
			: QuiverParts.ARROWS.indexOf(p.group()) < arrows ? 1 : 0).sum();
	}

	@Test
	void aQuiverHasTheElementsOfItsBoxesAndOfTheArrowsThatItShows() {
		for (int count = 0; count <= QuiverParts.ARROWS.size(); count++) {
			assertEquals(elements(count), QuiverJson.model(Style.ARROW, count, false).getAsJsonArray("elements").size());
		}
	}

	@Test
	void onlyTheTipsTakeATintAndEachElementTurnsByAnEulerRotation() {
		int tinted = 0;
		for (var element : QuiverJson.model(Style.TIPPED, QuiverParts.ARROWS.size(), false).getAsJsonArray("elements")) {
			JsonObject e = element.getAsJsonObject();
			assertTrue(e.getAsJsonObject("rotation").has("x"));
			for (String face : e.getAsJsonObject("faces").keySet()) {
				JsonObject f = e.getAsJsonObject("faces").getAsJsonObject(face);
				boolean tip = f.get("texture").getAsString().equals("#2");
				assertEquals(tip, f.has("tintindex"));
				tinted += tip ? 1 : 0;
			}
		}
		// Each tip has 2 faces.
		assertEquals(2 * QuiverParts.ALL.stream().filter(p -> p.kind() == QuiverParts.Kind.TIP).count(), tinted);
	}

	@Test
	void onlyATippedQuiverHasATintSourceAndItIsThePotion() {
		JsonObject tipped = QuiverJson.definition(Style.TIPPED, 2, false).getAsJsonObject("model");
		assertEquals("minecraft:potion", tipped.getAsJsonArray("tints").get(0).getAsJsonObject().get("type").getAsString());
		assertFalse(QuiverJson.definition(Style.ARROW, 2, false).getAsJsonObject("model").has("tints"));
		assertFalse(QuiverJson.definition(Style.TIPPED, 0, false).getAsJsonObject("model").has("tints"));
	}

	@Test
	void theModelNamesShareTheEmptyQuiver() {
		assertEquals(QuiverParts.modelName(Style.ARROW, 0, false), QuiverParts.modelName(Style.TIPPED, 0, false));
		assertEquals("wolf_quiver_tipped_2", QuiverParts.modelName(Style.TIPPED, 2, false));
		assertEquals("wolf_quiver_rider_tipped_2", QuiverParts.modelName(Style.TIPPED, 2, true));
	}
}
