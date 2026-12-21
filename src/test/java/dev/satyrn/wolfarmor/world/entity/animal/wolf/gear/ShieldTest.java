// Checks the back angle of the wolf shield. Plain math, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShieldTest {
	@Test
	void sourceBehindIsZero() {
		// Yaw 0 faces +z, so the back is -z.
		assertEquals(0.0, Shield.angleFromBack(0.0F, 0.0, -5.0), 1.0E-6);
	}

	@Test
	void sourceInFrontIsPi() {
		assertEquals(Math.PI, Shield.angleFromBack(0.0F, 0.0, 5.0), 1.0E-6);
	}

	@Test
	void sourceAtTheSideIsHalfPi() {
		assertEquals(Math.PI / 2.0, Shield.angleFromBack(0.0F, 5.0, 0.0), 1.0E-6);
	}

	@Test
	void blockChanceByDirection() {
		assertEquals(1.0F, Shield.blockChance(0.0));
		assertEquals(1.0F, Shield.blockChance(Shield.BACK_ANGLE));
		assertEquals(0.25F, Shield.blockChance(Math.PI / 2.0));
		assertEquals(0.05F, Shield.blockChance(Math.toRadians(120.0)));
		assertEquals(0.05F, Shield.blockChance(Math.PI));
	}

	@Test
	void turnedWolfHasTurnedBack() {
		// Yaw 90 faces -x, so the back is +x.
		assertEquals(0.0, Shield.angleFromBack(90.0F, 5.0, 0.0), 1.0E-6);
	}
}
