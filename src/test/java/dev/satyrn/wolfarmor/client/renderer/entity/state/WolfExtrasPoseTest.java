// Checks the hold method of a main hand item. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfExtrasPoseTest {
	@Test
	void anItemOfTheHandleTagUsesTheHandlePose() {
		assertTrue(WolfExtrasBuilder.usesHandlePose(true, false, false, false, false));
	}

	@Test
	void aToolOutsideTheTagFallsBackToTheHandlePose() {
		assertTrue(WolfExtrasBuilder.usesHandlePose(false, true, false, false, false));
	}

	@Test
	void swordsSpearsAndTridentsKeepTheirOwnPose() {
		assertFalse(WolfExtrasBuilder.usesHandlePose(false, true, true, false, false));
		assertFalse(WolfExtrasBuilder.usesHandlePose(false, true, false, true, false));
		assertFalse(WolfExtrasBuilder.usesHandlePose(false, true, false, false, true));
	}

	@Test
	void anItemThatIsNoToolUsesTheFoodPose() {
		assertFalse(WolfExtrasBuilder.usesHandlePose(false, false, false, false, false));
	}
}
