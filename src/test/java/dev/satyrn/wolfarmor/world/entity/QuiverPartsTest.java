// Checks the place of the potion particles of a quiver and the arrows of the quiver parts. Plain classes, so no game
// bootstrap runs.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class QuiverPartsTest {
	@Test
	void theParticlesAppearAboveTheBackOfAStandingWolf() {
		Vec3 at = QuiverParts.particleAt(new Vec3(10.0D, 64.0D, 20.0D), 0.0F, false, false, RandomSource.create(1L));
		assertEquals(10.0D, at.x, 0.11D);
		assertEquals(20.1D, at.z, 0.11D);
		assertTrue(at.y >= 64.85D && at.y <= 65.0D);
	}

	@Test
	void aSittingWolfHasTheParticlesLower() {
		Vec3 standing = QuiverParts.particleAt(Vec3.ZERO, 0.0F, false, false, RandomSource.create(2L));
		Vec3 sitting = QuiverParts.particleAt(Vec3.ZERO, 0.0F, true, false, RandomSource.create(2L));
		assertTrue(sitting.y < standing.y);
	}

	@Test
	void eachArrowHasAPart() {
		for (String arrow : QuiverParts.ARROWS) {
			assertTrue(QuiverParts.ALL.stream().anyMatch(p -> p.group().equals(arrow)));
		}
	}

	@Test
	void theAsideParticlesAreOnTheLeftSide() {
		Vec3 at = QuiverParts.particleAt(Vec3.ZERO, 0.0F, false, true, RandomSource.create(3L));
		assertEquals(0.34D, at.x, 0.11D);
	}

	@Test
	void theAsidePoseMovesTheQuiverAndKeepsTheParts() {
		assertEquals(QuiverParts.ALL.stream().map(QuiverParts.Part::name).toList(),
			QuiverParts.ASIDE.stream().map(QuiverParts.Part::name).toList());
		for (int i = 0; i < QuiverParts.ALL.size(); i++) {
			// The strap stays. All other parts move.
			assertEquals(QuiverParts.ALL.get(i).name().equals("strap"), QuiverParts.ALL.get(i).equals(QuiverParts.ASIDE.get(i)),
				QuiverParts.ALL.get(i).name());
		}
	}
}
