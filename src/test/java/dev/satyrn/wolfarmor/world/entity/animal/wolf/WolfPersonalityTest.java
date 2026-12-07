// Checks the personality rules of a wolf. The rules take plain flags, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality.Reason;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality.Target;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality.Threat;
import org.junit.jupiter.api.Test;

class WolfPersonalityTest {
	private static final Target CREEPER = new Target(true, false, true, false, false, false, false, false, Threat.OWNER);
	private static final Target SKELETON = new Target(false, true, true, false, false, false, false, false, Threat.OWNER);
	private static final Target HOSTILE = new Target(false, false, true, false, false, false, false, false, Threat.OWNER);
	private static final Target HOSTILE_IDLE = new Target(false, false, true, false, false, false, false, false, Threat.NONE);
	private static final Target PASSIVE = new Target(false, false, false, true, false, false, false, false, Threat.NONE);
	private static final Target PLAYER = new Target(false, false, false, false, true, false, false, false, Threat.NONE);
	private static final Target TINY_SLIME = new Target(false, false, true, false, false, true, false, false, Threat.OWNER);
	private static final Target IGNORED = new Target(false, false, true, false, false, false, false, true, Threat.NONE);
	private static final Target CALM_PIGLIN = new Target(false, false, true, false, false, false, true, false, Threat.NONE);

	@Test
	void noPersonalityAttacksACreeper() {
		for (WolfPersonality personality : WolfPersonality.values()) {
			for (Reason reason : Reason.values()) {
				assertFalse(personality.allows(reason, CREEPER, true), personality + " " + reason);
			}
		}
	}

	@Test
	void normalAllowsEverythingElse() {
		for (Reason reason : Reason.values()) {
			assertTrue(WolfPersonality.NORMAL.allows(reason, HOSTILE, false));
			assertTrue(WolfPersonality.NORMAL.allows(reason, PASSIVE, false));
			assertTrue(WolfPersonality.NORMAL.allows(reason, PLAYER, false));
			assertTrue(WolfPersonality.NORMAL.allows(reason, TINY_SLIME, false));
		}
	}

	@Test
	void timidFightsOnlyOnCommandAgainstPassiveMobs() {
		assertTrue(WolfPersonality.TIMID.allows(Reason.COMMAND, PASSIVE, false));
		assertFalse(WolfPersonality.TIMID.allows(Reason.COMMAND, HOSTILE, false));
		assertFalse(WolfPersonality.TIMID.allows(Reason.OWNER_HURT_BY, HOSTILE, false));
		assertFalse(WolfPersonality.TIMID.allows(Reason.PROXIMITY, HOSTILE, false));
		assertFalse(WolfPersonality.TIMID.allows(Reason.HURT_BY, HOSTILE, false));
	}

	@Test
	void timidFightsBackOnlyWhenCornered() {
		assertTrue(WolfPersonality.TIMID.allows(Reason.HURT_BY, HOSTILE, true));
		assertFalse(WolfPersonality.TIMID.allows(Reason.OWNER_HURT_BY, HOSTILE, true));
	}

	@Test
	void cautiousProtectsAndFightsBackButNeverStartsAFight() {
		assertTrue(WolfPersonality.CAUTIOUS.allows(Reason.OWNER_HURT_BY, HOSTILE, false));
		assertTrue(WolfPersonality.CAUTIOUS.allows(Reason.HURT_BY, HOSTILE, false));
		assertFalse(WolfPersonality.CAUTIOUS.allows(Reason.PROXIMITY, HOSTILE, false));
		assertTrue(WolfPersonality.CAUTIOUS.allows(Reason.COMMAND, PASSIVE, false));
		assertFalse(WolfPersonality.CAUTIOUS.allows(Reason.COMMAND, HOSTILE, false));
	}

	@Test
	void timidAndCautiousNeverTargetASkeleton() {
		for (Reason reason : Reason.values()) {
			assertFalse(WolfPersonality.TIMID.allows(reason, SKELETON, true));
			assertFalse(WolfPersonality.CAUTIOUS.allows(reason, SKELETON, true));
		}
		assertTrue(WolfPersonality.GALLANT.allows(Reason.OWNER_HURT_BY, SKELETON, false));
	}

	@Test
	void gallantScansOnlyHostilesThatTargetSomeone() {
		assertTrue(WolfPersonality.GALLANT.allows(Reason.PROXIMITY, HOSTILE, false));
		assertFalse(WolfPersonality.GALLANT.allows(Reason.PROXIMITY, HOSTILE_IDLE, false));
		assertFalse(WolfPersonality.GALLANT.allows(Reason.PROXIMITY, PASSIVE, false));
		assertFalse(WolfPersonality.GALLANT.allows(Reason.PROXIMITY, PLAYER, false));
	}

	@Test
	void gallantRefusesATinySlimeForEveryReason() {
		for (Reason reason : Reason.values()) {
			assertFalse(WolfPersonality.GALLANT.allows(reason, TINY_SLIME, false), reason.toString());
			assertTrue(WolfPersonality.AGGRESSIVE.allows(reason, TINY_SLIME, false) || reason == Reason.PROXIMITY);
		}
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, TINY_SLIME, false));
	}

	@Test
	void aggressiveScansEveryHostileMob() {
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, HOSTILE, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, HOSTILE_IDLE, false));
		assertFalse(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, PASSIVE, false));
		assertFalse(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, PLAYER, false));
	}

	@Test
	void aggressiveSkipsACalmPiglinOnlyForTheScan() {
		assertFalse(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, CALM_PIGLIN, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.COMMAND, CALM_PIGLIN, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.HURT_BY, CALM_PIGLIN, false));
	}

	@Test
	void aggressiveSkipsATaggedMobOnlyForTheScan() {
		assertFalse(WolfPersonality.AGGRESSIVE.allows(Reason.PROXIMITY, IGNORED, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.COMMAND, IGNORED, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.HURT_BY, IGNORED, false));
		assertTrue(WolfPersonality.AGGRESSIVE.allows(Reason.OWNER_HURT_BY, IGNORED, false));
	}

	@Test
	void gallantSkipsATaggedMobOnlyForTheScan() {
		Target tagged = new Target(false, false, true, false, false, false, false, true, Threat.OWNER);
		assertFalse(WolfPersonality.GALLANT.allows(Reason.PROXIMITY, tagged, false));
		assertTrue(WolfPersonality.GALLANT.allows(Reason.COMMAND, tagged, false));
		assertTrue(WolfPersonality.GALLANT.allows(Reason.OWNER_HURT_BY, tagged, false));
	}

	@Test
	void gallantRanksTheOwnerThenTheWolfThenAnAlly() {
		assertTrue(WolfPersonality.GALLANT.rank(Threat.OWNER) < WolfPersonality.GALLANT.rank(Threat.SELF));
		assertTrue(WolfPersonality.GALLANT.rank(Threat.SELF) < WolfPersonality.GALLANT.rank(Threat.ALLY));
		assertTrue(WolfPersonality.GALLANT.rank(Threat.ALLY) < WolfPersonality.GALLANT.rank(Threat.NONE));
	}

	@Test
	void aggressiveRanksTheWolfThenTheOwnerThenAnAllyThenNobody() {
		assertTrue(WolfPersonality.AGGRESSIVE.rank(Threat.SELF) < WolfPersonality.AGGRESSIVE.rank(Threat.OWNER));
		assertTrue(WolfPersonality.AGGRESSIVE.rank(Threat.OWNER) < WolfPersonality.AGGRESSIVE.rank(Threat.ALLY));
		assertTrue(WolfPersonality.AGGRESSIVE.rank(Threat.ALLY) < WolfPersonality.AGGRESSIVE.rank(Threat.NONE));
	}

	@Test
	void childOfEqualParentsKeepsTheirPersonality() {
		for (WolfPersonality personality : WolfPersonality.values()) {
			assertEquals(personality, WolfPersonality.blend(personality, personality, true));
			assertEquals(personality, WolfPersonality.blend(personality, personality, false));
		}
	}

	@Test
	void childOfParentsWithAMiddleGetsTheMiddle() {
		assertEquals(WolfPersonality.CAUTIOUS, WolfPersonality.blend(WolfPersonality.TIMID, WolfPersonality.NORMAL, true));
		assertEquals(WolfPersonality.NORMAL, WolfPersonality.blend(WolfPersonality.CAUTIOUS, WolfPersonality.GALLANT, false));
		assertEquals(WolfPersonality.GALLANT, WolfPersonality.blend(WolfPersonality.NORMAL, WolfPersonality.AGGRESSIVE, false));
	}

	@Test
	void childOfAdjacentParentsGetsOneOfThem() {
		assertEquals(WolfPersonality.TIMID, WolfPersonality.blend(WolfPersonality.TIMID, WolfPersonality.CAUTIOUS, false));
		assertEquals(WolfPersonality.CAUTIOUS, WolfPersonality.blend(WolfPersonality.CAUTIOUS, WolfPersonality.TIMID, true));
		assertEquals(WolfPersonality.GALLANT, WolfPersonality.blend(WolfPersonality.GALLANT, WolfPersonality.NORMAL, true));
	}

	@Test
	void childOfFarParentsWithoutAMiddleGetsOneOfTheTwoMiddles() {
		assertEquals(WolfPersonality.CAUTIOUS, WolfPersonality.blend(WolfPersonality.TIMID, WolfPersonality.GALLANT, false));
		assertEquals(WolfPersonality.NORMAL, WolfPersonality.blend(WolfPersonality.TIMID, WolfPersonality.GALLANT, true));
	}

	@Test
	void randomPicksByIndex() {
		assertEquals(WolfPersonality.TIMID, WolfPersonality.random(0));
		assertEquals(WolfPersonality.AGGRESSIVE, WolfPersonality.random(4));
	}

	@Test
	void labelIsCapitalized() {
		assertEquals("Timid", WolfPersonality.TIMID.label());
		assertEquals("Aggressive", WolfPersonality.AGGRESSIVE.label());
	}

	@Test
	void idRoundTripsAndUnknownIdIsNormal() {
		for (WolfPersonality personality : WolfPersonality.values()) {
			assertEquals(personality, WolfPersonality.byId(personality.id()));
		}
		assertEquals(WolfPersonality.NORMAL, WolfPersonality.byId("nonsense"));
		assertEquals(WolfPersonality.NORMAL, WolfPersonality.byId(null));
	}
}
