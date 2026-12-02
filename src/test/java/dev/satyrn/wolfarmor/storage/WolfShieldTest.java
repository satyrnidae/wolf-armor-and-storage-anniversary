// Checks the back angle of the wolf shield. Plain math, so no game bootstrap is needed.
package dev.satyrn.wolfarmor.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WolfShieldTest {
	@Test
	void sourceBehindIsZero() {
		// Yaw 0 faces +z, so the back is -z.
		assertEquals(0.0, WolfShield.angleFromBack(0.0F, 0.0, -5.0), 1.0E-6);
	}

	@Test
	void sourceInFrontIsPi() {
		assertEquals(Math.PI, WolfShield.angleFromBack(0.0F, 0.0, 5.0), 1.0E-6);
	}

	@Test
	void sourceAtTheSideIsHalfPi() {
		assertEquals(Math.PI / 2.0, WolfShield.angleFromBack(0.0F, 5.0, 0.0), 1.0E-6);
	}

	@Test
	void turnedWolfHasTurnedBack() {
		// Yaw 90 faces -x, so the back is +x.
		assertEquals(0.0, WolfShield.angleFromBack(90.0F, 5.0, 0.0), 1.0E-6);
	}
}
