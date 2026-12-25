// Checks the conversion from the frame of Blockbench to the frame of the entity model, and the rules of the chest and
// the quiver. The tests make their own models, so a new shape of a shipped model does not break them. The last test
// reads the shipped models and fails if one of them breaks a rule.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class BbModelPartsTest {
	private static final float EPSILON = 0.001F;
	private static final float[] ZERO = {0, 0, 0};

	private static BbModel.Cube cube(final String name, final float[] from, final float[] to, final float[] rotation,
		final String texture, final boolean boxUv) {
		Map<String, float[]> faces = Map.of("north", new float[] {0, 0, 13, 5}, "south", new float[] {19, 0, 32, 5},
			"east", new float[] {0, 5, 5, 10});
		return new BbModel.Cube(name, from, to, ZERO, rotation, 4, 6, 0, faces, texture, 16, 32, boxUv, false);
	}

	private static BbModel.Cube pack(final String name) {
		return cube(name, new float[] {3, 10, 2}, new float[] {5, 12, 7}, ZERO, "chest.png", true);
	}

	private static BbModel.Group group(final String name, final float[] origin, final float[] rotation,
		final boolean reference, final BbModel.Cube... cubes) {
		return new BbModel.Group(name, origin, rotation, List.of(cubes), reference, false);
	}

	private static BbModel chest(final BbModel.Cube right) {
		return new BbModel("chest", List.of(
			group("backpack_right", new float[] {0, 10, 2}, new float[] {0, 0, -8}, true, right),
			group("backpack_left", new float[] {0, 10, 2}, new float[] {0, 0, 8}, true, pack("left"))));
	}

	/** A quiver with one box and some arrows that have one plane each. */
	private static BbModel quiver(final BbModel.Cube box, final BbModel.Cube plane, final String... arrows) {
		List<BbModel.Group> groups = new ArrayList<>();
		groups.add(group("", ZERO, ZERO, false, box));
		for (String arrow : arrows) {
			groups.add(group(arrow, ZERO, ZERO, false, plane, plane));
		}
		return new BbModel("quiver", groups);
	}

	private static BbModel.Cube box() {
		return cube("quiver", new float[] {1, 16, -1}, new float[] {4, 24, 1}, new float[] {10, 20, 30}, "quiver.png", true);
	}

	private static BbModel.Cube shaft() {
		return cube("shaft_cross_ns", new float[] {0, 12, 3}, new float[] {6.5F, 14, 3}, ZERO, "arrow.png", false);
	}

	private static void assertBroken(final String word, final Runnable check) {
		String message = assertThrows(IllegalStateException.class, check::run).getMessage();
		assertTrue(message.contains(word), message);
	}

	@Test
	void aChestBoxHasTheFrameOfTheEntityModel() {
		ChestParts.Side side = ChestParts.read(chest(pack("right")), "backpack_right");
		assertEquals(14.0F, side.pivotY(), EPSILON);
		assertEquals(Math.toRadians(-8.0D), side.roll(), EPSILON);
		ChestParts.Box box = side.boxes().getFirst();
		assertEquals(-5.0F, box.x(), EPSILON);
		assertEquals(-2.0F, box.y(), EPSILON);
		assertEquals(0.0F, box.z(), EPSILON);
		assertEquals(2, box.width());
		assertEquals(5, box.depth());
	}

	@Test
	void aQuiverPartHasTheFrameOfTheEntityModel() {
		List<QuiverParts.Part> parts = QuiverParts.parts(quiver(box(), shaft(), "arrow_1", "arrow_2", "arrow_3"));
		QuiverParts.Part quiver = parts.getFirst();
		assertEquals(-4.0F, quiver.x(), EPSILON);
		assertEquals(-24.0F, quiver.y(), EPSILON);
		assertEquals(24.0F, quiver.py(), EPSILON);
		assertEquals(-10.0F, quiver.rx(), EPSILON);
		assertEquals(30.0F, quiver.rz(), EPSILON);
		QuiverParts.Part shaft = parts.get(1);
		assertEquals(13, shaft.width());
		assertEquals(0.5F, shaft.scaleX(), EPSILON);
		assertEquals(0.4F, shaft.scaleY(), EPSILON);
		assertEquals(6, shaft.southU());
		// The 2 planes of an arrow have one name in the model, and each part gets its own name.
		assertEquals(parts.size(), parts.stream().map(QuiverParts.Part::name).distinct().count());
	}

	@Test
	void theQuiverTakesUpTo64ArrowsInTheOrderOfTheirNumbers() {
		String[] names = IntStream.rangeClosed(1, 64).mapToObj(i -> "arrow_" + i).toArray(String[]::new);
		BbModel model = QuiverParts.check(quiver(box(), shaft(), names));
		List<String> order = QuiverParts.parts(model).stream().map(QuiverParts.Part::group).filter(g -> !g.isEmpty())
			.distinct().toList();
		assertEquals(64, order.size());
		assertEquals(List.of(names), QuiverParts.arrows(model));
		String[] more = IntStream.rangeClosed(1, 65).mapToObj(i -> "arrow_" + i).toArray(String[]::new);
		assertBroken("1 to 64", () -> QuiverParts.check(quiver(box(), shaft(), more)));
	}

	@Test
	void theTurnOfAGroupMovesAndTurnsItsPlanes() {
		BbModel.Cube plane = shaft();
		BbModel.Group group = group("arrow_1", new float[] {0, 24, 0}, new float[] {0, 0, 90}, false, plane);
		BbModel.Cube moved = new BbModel.Cube(plane.name(), plane.from(), plane.to(), new float[] {0, 25, 0},
			new float[] {0, 0, 10}, 0, 0, 0, plane.faces(), plane.texture(), 16, 32, false, false);
		BbModel.Group turned = group(group.name(), group.origin(), group.rotation(), false, moved);
		QuiverParts.Part part = QuiverParts.parts(new BbModel("quiver", List.of(turned))).getFirst();
		assertEquals(1.0F, part.px(), EPSILON);
		assertEquals(0.0F, part.py(), EPSILON);
		assertEquals(100.0F, part.rz(), EPSILON);
	}

	@Test
	void aBrokenChestNamesTheRule() {
		float[] from = {3, 10, 2};
		float[] to = {5, 12, 7};
		ChestParts.check(chest(pack("right")));
		assertBroken("box UV", () -> ChestParts.check(chest(cube("c", from, to, ZERO, "chest.png", false))));
		assertBroken("texture", () -> ChestParts.check(chest(cube("c", from, to, ZERO, null, true))));
		assertBroken("chest texture", () -> ChestParts.check(chest(cube("c", from, to, ZERO, "wolf.png", true))));
		assertBroken("whole number",
			() -> ChestParts.check(chest(cube("c", from, new float[] {5.5F, 12, 7}, ZERO, "chest.png", true))));
		assertBroken("cannot turn", () -> ChestParts.read(
			chest(cube("c", from, to, new float[] {0, 5, 0}, "chest.png", true)), "backpack_right"));
		assertBroken("backpack_right", () -> ChestParts.check(new BbModel("chest", List.of())));
		BbModel.Group nested = new BbModel.Group("backpack_right", ZERO, ZERO, List.of(pack("p")), true, true);
		assertBroken("group in it", () -> ChestParts.check(new BbModel("chest", List.of(nested))));
		assertBroken("group wolf",
			() -> ChestParts.check(new BbModel("chest", List.of(group("", ZERO, ZERO, false, pack("p"))))));
	}

	@Test
	void aBrokenQuiverNamesTheRule() {
		QuiverParts.check(quiver(box(), shaft(), "arrow_1"));
		assertBroken("start with arrow", () -> QuiverParts.check(quiver(box(), shaft())));
		assertBroken("start with arrow", () -> QuiverParts.check(quiver(box(), shaft(), "arrow_1", "bolt")));
		assertBroken("box UV", () -> QuiverParts.check(quiver(shaft(), shaft(), "arrow_1", "arrow_2", "arrow_3")));
		assertBroken("shaft, tip or back", () -> QuiverParts.check(quiver(box(), box(), "arrow_1", "arrow_2", "arrow_3")));
		BbModel.Cube thick = cube("shaft", ZERO, new float[] {6, 2, 1}, ZERO, "arrow.png", false);
		assertBroken("flat", () -> QuiverParts.check(quiver(box(), thick, "arrow_1", "arrow_2", "arrow_3")));
	}

	@Test
	void theReaderStopsOnAGroupInAGroupAndOnAnElementThatIsNotACube() {
		String nested = """
			{"elements": [], "textures": [], "outliner": [{"uuid": "a", "name": "arrow_1",
			"children": [{"uuid": "b", "name": "inner", "children": []}]}]}""";
		assertBroken("group in it", () -> BbModel.read("m", JsonParser.parseString(nested).getAsJsonObject()));
		String mesh = """
			{"elements": [{"uuid": "a", "name": "blob", "type": "mesh"}], "textures": [], "outliner": ["a"]}""";
		assertBroken("not a cube", () -> BbModel.read("m", JsonParser.parseString(mesh).getAsJsonObject()));
	}

	@Test
	void theShippedModelsFollowTheRules() {
		assertFalse(ChestParts.side(false).boxes().isEmpty());
		assertFalse(ChestParts.side(true).boxes().isEmpty());
		assertFalse(QuiverParts.ARROWS.isEmpty());
		assertFalse(QuiverParts.ALL.isEmpty());
	}
}
