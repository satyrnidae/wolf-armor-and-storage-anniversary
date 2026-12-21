// Checks the hold method of a main hand item. Plain logic, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LayerExtrasPoseTest {
	@Test
	void anItemOfTheHandleTagUsesTheHandlePose() {
		assertTrue(LayerExtrasBuilder.usesHandlePose(true, false, false, false, false));
	}

	@Test
	void aToolOutsideTheTagFallsBackToTheHandlePose() {
		assertTrue(LayerExtrasBuilder.usesHandlePose(false, true, false, false, false));
	}

	@Test
	void swordsSpearsAndTridentsKeepTheirOwnPose() {
		assertFalse(LayerExtrasBuilder.usesHandlePose(false, true, true, false, false));
		assertFalse(LayerExtrasBuilder.usesHandlePose(false, true, false, true, false));
		assertFalse(LayerExtrasBuilder.usesHandlePose(false, true, false, false, true));
	}

	@Test
	void anItemThatIsNoToolUsesTheFoodPose() {
		assertFalse(LayerExtrasBuilder.usesHandlePose(false, false, false, false, false));
	}
}
