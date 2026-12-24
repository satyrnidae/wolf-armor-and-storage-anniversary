// Checks the claim of a Copper Golem on a wolf. A claim lasts 80 ticks and only one golem holds it.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WolfGolemClaimsTest {
	private final UUID wolf = UUID.randomUUID();
	private final UUID golemA = UUID.randomUUID();
	private final UUID golemB = UUID.randomUUID();

	@BeforeEach
	void clear() {
		WolfGolemClaims.clear();
	}

	@Test
	void firstGolemClaimsAndSecondGolemFails() {
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemA, 100L));
		assertFalse(WolfGolemClaims.claim(this.wolf, this.golemB, 101L));
		assertTrue(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 101L));
		assertFalse(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemA, 101L));
	}

	@Test
	void holderRefreshesItsClaim() {
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemA, 100L));
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemA, 170L));
		// The refresh moved the expiry to tick 250.
		assertTrue(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 249L));
		assertFalse(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 250L));
	}

	@Test
	void claimExpiresAfter80Ticks() {
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemA, 100L));
		assertTrue(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 179L));
		assertFalse(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 180L));
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemB, 180L));
	}

	@Test
	void releaseFreesTheClaimOfTheHolderOnly() {
		assertTrue(WolfGolemClaims.claim(this.wolf, this.golemA, 100L));
		WolfGolemClaims.release(this.wolf, this.golemB);
		assertTrue(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 101L));
		WolfGolemClaims.release(this.wolf, this.golemA);
		assertFalse(WolfGolemClaims.isClaimedByOther(this.wolf, this.golemB, 101L));
	}
}
