// Checks the conversion of a rider model to the frame of the rider, and the rules of a rider. The tests make their own
// models, so a new shape of a shipped rider does not break them. The last test reads the shipped models.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RiderBoxesTest {
	private static final float EPSILON = 0.001F;
	private static final float[] ZERO = {0, 0, 0};
	private static final List<String> NAMES = List.of("head", "body", "left_hand", "right_arm", "left_leg", "right_leg");

	private static BbModel.Cube cube(final float[] rotation) {
		return new BbModel.Cube("c", new float[] {2, 3, -1}, new float[] {4, 8, 1}, ZERO, rotation, 36, 15, 0, Map.of(),
			"rider.png", 64, 64, true, false);
	}

	/** A rider with the hips at y 3 and one cube in each group. */
	private static BbModel rider(final List<String> names, final float[] rotation) {
		List<BbModel.Group> groups = new ArrayList<>();
		for (String name : names) {
			groups.add(new BbModel.Group(name, new float[] {3, name.endsWith("_leg") ? 3 : 7.5F, 0}, ZERO,
				List.of(cube(rotation)), false, false));
		}
		return new BbModel("test", groups);
	}

	private static void assertBroken(final String word, final BbModel model) {
		String message = assertThrows(IllegalStateException.class, () -> RiderBoxes.read(model)).getMessage();
		assertTrue(message.contains(word), message);
	}

	@Test
	void aPartHasThePivotAndTheBoxInTheFrameOfTheRider() {
		List<RiderBoxes.Part> parts = RiderBoxes.read(rider(NAMES, ZERO));
		RiderBoxes.Part arm = parts.stream().filter(p -> p.name().equals("left_arm")).findFirst().orElseThrow();
		assertEquals(-3.0F, arm.pivotX(), EPSILON);
		assertEquals(-4.5F, arm.pivotY(), EPSILON);
		RiderBoxes.Box box = arm.boxes().getFirst();
		assertEquals(-1.0F, box.x(), EPSILON);
		assertEquals(-0.5F, box.y(), EPSILON);
		assertEquals(5, box.height());
	}

	@Test
	void aBrokenRiderNamesTheRule() {
		assertBroken("group head", rider(NAMES.subList(1, NAMES.size()), ZERO));
		List<String> extra = new ArrayList<>(NAMES);
		extra.add("tail");
		assertBroken("tail", rider(extra, ZERO));
		extra.set(extra.size() - 1, "left_arm");
		assertBroken("2 groups", rider(extra, ZERO));
		assertBroken("cannot turn", rider(NAMES, new float[] {0, 10, 0}));
	}

	@Test
	void theLimbsOfTheRigLieForward() {
		for (RiderBoxes.Part part : RiderBoxes.rigParts(MangudaiKind.TRIDENT, false)) {
			boolean limb = part.name().endsWith("_arm") || part.name().endsWith("_leg");
			for (RiderBoxes.Box box : part.boxes()) {
				assertEquals(limb, box.turned());
			}
		}
	}

	@Test
	void theShippedRidersFollowTheRules() {
		for (MangudaiKind kind : MangudaiKind.values()) {
			assertFalse(RiderBoxes.parts(kind).isEmpty());
		}
	}
}
