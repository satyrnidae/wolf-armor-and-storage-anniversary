// The claims of Copper Golems on wolves. A claim is a lease of 80 ticks. One golem holds the claim of a wolf at a time,
// so 2 golems never take items from the same wolf at once. The holder renews the claim while it works.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WolfGolemClaims {
	/** Ticks until a claim expires if the holder does not renew it. */
	public static final int EXPIRY_TICKS = 80;

	private record Claim(UUID golem, long expiresAt) {
	}

	/** The server thread is the only user, so the map needs no lock. */
	private static final Map<UUID, Claim> CLAIMS = new HashMap<>();

	private WolfGolemClaims() {
	}

	/** Takes or renews the claim of a wolf. Returns false if another golem holds a live claim. */
	public static boolean claim(UUID wolf, UUID golem, long gameTime) {
		if (isClaimedByOther(wolf, golem, gameTime)) {
			return false;
		}
		CLAIMS.put(wolf, new Claim(golem, gameTime + EXPIRY_TICKS));
		return true;
	}

	/** True if a golem other than this one holds a live claim on the wolf. */
	public static boolean isClaimedByOther(UUID wolf, UUID golem, long gameTime) {
		Claim claim = CLAIMS.get(wolf);
		if (claim == null) {
			return false;
		}
		if (gameTime >= claim.expiresAt()) {
			CLAIMS.remove(wolf);
			return false;
		}
		return !claim.golem().equals(golem);
	}

	/** Ends the claim of a wolf if this golem holds it. */
	public static void release(UUID wolf, UUID golem) {
		CLAIMS.computeIfPresent(wolf, (key, claim) -> claim.golem().equals(golem) ? null : claim);
	}

	/** Removes every claim. Nothing in the mod calls it. A claim expires after 80 ticks, so the map needs no reset. */
	public static void clear() {
		CLAIMS.clear();
	}
}
