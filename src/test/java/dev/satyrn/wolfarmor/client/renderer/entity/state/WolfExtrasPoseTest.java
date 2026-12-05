// Checks the fallback pose of a main hand item. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfExtrasPoseTest {
	@Test
	void anAxeAndAMaceUseTheAxePose() {
		assertTrue(WolfExtrasBuilder.usesAxePose(true, false, true, false, false, false));
		assertTrue(WolfExtrasBuilder.usesAxePose(false, true, true, false, false, false));
	}

	@Test
	void aToolOfAnotherKindFallsBackToTheAxePose() {
		// A pickaxe, a shovel or a hoe that a pack adds to the tag.
		assertTrue(WolfExtrasBuilder.usesAxePose(false, false, true, false, false, false));
	}

	@Test
	void swordsSpearsAndTridentsKeepTheirOwnPose() {
		assertFalse(WolfExtrasBuilder.usesAxePose(false, false, true, true, false, false));
		assertFalse(WolfExtrasBuilder.usesAxePose(false, false, true, false, true, false));
		assertFalse(WolfExtrasBuilder.usesAxePose(false, false, true, false, false, true));
	}

	@Test
	void anItemThatIsNoToolUsesTheFoodPose() {
		assertFalse(WolfExtrasBuilder.usesAxePose(false, false, false, false, false, false));
	}

	@Test
	void aToolOfTheTagIsNotHung() {
		assertFalse(WolfExtrasBuilder.hangs(true, true));
		assertTrue(WolfExtrasBuilder.hangs(true, false));
		assertFalse(WolfExtrasBuilder.hangs(false, false));
	}
}
