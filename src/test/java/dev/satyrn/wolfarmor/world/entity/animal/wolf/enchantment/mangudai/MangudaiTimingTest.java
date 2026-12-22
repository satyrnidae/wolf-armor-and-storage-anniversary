// Checks the fire speed numbers of the Mangudai rider. Plain math, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MangudaiTimingTest {
	@Test
	void bowWaitGrowsWithDistance() {
		assertEquals(20, MangudaiTiming.wait(MangudaiKind.BOW, 0.0));
		assertEquals(30, MangudaiTiming.wait(MangudaiKind.BOW, 7.5));
		assertEquals(40, MangudaiTiming.wait(MangudaiKind.BOW, 15.0));
		assertEquals(40, MangudaiTiming.wait(MangudaiKind.BOW, 40.0));
	}

	@Test
	void bowPowerGrowsWithDistance() {
		assertEquals(0.1F, MangudaiTiming.power(MangudaiKind.BOW, 0.5), 1.0E-6F);
		assertEquals(0.5F, MangudaiTiming.power(MangudaiKind.BOW, 7.5), 1.0E-6F);
		assertEquals(1.0F, MangudaiTiming.power(MangudaiKind.BOW, 30.0), 1.0E-6F);
	}

	@Test
	void otherKindsShootAtFullPower() {
		assertEquals(1.0F, MangudaiTiming.power(MangudaiKind.CROSSBOW, 1.0));
		assertEquals(1.0F, MangudaiTiming.power(MangudaiKind.TRIDENT, 1.0));
	}

	@Test
	void tridentCycleIs40Ticks() {
		assertEquals(40, MangudaiTiming.draw(MangudaiKind.TRIDENT, 0) + MangudaiTiming.wait(MangudaiKind.TRIDENT, 5.0));
	}

	@Test
	void crossbowLoadsThenHoldsThenReloadsAtOnce() {
		assertEquals(25, MangudaiTiming.draw(MangudaiKind.CROSSBOW, 25));
		assertEquals(20, MangudaiTiming.hold(MangudaiKind.CROSSBOW, 0));
		assertEquals(39, MangudaiTiming.hold(MangudaiKind.CROSSBOW, 19));
		assertEquals(39, MangudaiTiming.hold(MangudaiKind.CROSSBOW, 500));
		assertEquals(0, MangudaiTiming.wait(MangudaiKind.CROSSBOW, 5.0));
	}

	@Test
	void pullStagesFollowTheDraw() {
		assertEquals("mangudai_bow_pull_0", MangudaiTiming.stage(MangudaiKind.BOW, MangudaiState.Phase.DRAW, 0.1));
		assertEquals("mangudai_bow_pull_1", MangudaiTiming.stage(MangudaiKind.BOW, MangudaiState.Phase.DRAW, 0.7));
		assertEquals("mangudai_bow_pull_2", MangudaiTiming.stage(MangudaiKind.BOW, MangudaiState.Phase.DRAW, 0.95));
		assertEquals(null, MangudaiTiming.stage(MangudaiKind.BOW, MangudaiState.Phase.WAIT, 0.5));
		assertEquals("mangudai_crossbow_arrow", MangudaiTiming.stage(MangudaiKind.CROSSBOW, MangudaiState.Phase.HOLD, 0.5));
		assertEquals(null, MangudaiTiming.stage(MangudaiKind.TRIDENT, MangudaiState.Phase.DRAW, 0.5));
	}

	@Test
	void rangesMatchTheVanillaMobs() {
		assertEquals(15.0, MangudaiTiming.range(MangudaiKind.BOW));
		assertEquals(8.0, MangudaiTiming.range(MangudaiKind.CROSSBOW));
		assertEquals(10.0, MangudaiTiming.range(MangudaiKind.TRIDENT));
	}
}
