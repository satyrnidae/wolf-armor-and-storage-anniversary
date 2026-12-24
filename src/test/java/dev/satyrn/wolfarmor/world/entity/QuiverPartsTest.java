// Checks the place of the potion particles of a quiver and the table of the quiver parts. Plain classes, so no game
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
		Vec3 at = QuiverParts.particleAt(new Vec3(10.0D, 64.0D, 20.0D), 0.0F, false, RandomSource.create(1L));
		assertEquals(10.0D, at.x, 0.11D);
		assertEquals(20.1D, at.z, 0.11D);
		assertTrue(at.y >= 64.85D && at.y <= 65.0D);
	}

	@Test
	void aSittingWolfHasTheParticlesLower() {
		Vec3 standing = QuiverParts.particleAt(Vec3.ZERO, 0.0F, false, RandomSource.create(2L));
		Vec3 sitting = QuiverParts.particleAt(Vec3.ZERO, 0.0F, true, RandomSource.create(2L));
		assertTrue(sitting.y < standing.y);
	}

	@Test
	void eachArrowHasTwoShaftsTwoTipsAndABack() {
		for (String arrow : QuiverParts.ARROWS) {
			long shafts = QuiverParts.ALL.stream().filter(p -> p.group().equals(arrow) && p.kind() == QuiverParts.Kind.SHAFT).count();
			long tips = QuiverParts.ALL.stream().filter(p -> p.group().equals(arrow) && p.kind() == QuiverParts.Kind.TIP).count();
			long backs = QuiverParts.ALL.stream().filter(p -> p.group().equals(arrow) && p.kind() == QuiverParts.Kind.BACK).count();
			assertEquals(2, shafts);
			assertEquals(2, tips);
			assertEquals(1, backs);
		}
	}
}
