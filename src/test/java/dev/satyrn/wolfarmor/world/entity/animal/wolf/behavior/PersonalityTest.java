// Checks the personality rules of a wolf. The rules take plain flags, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Reason;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Target;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Threat;
import org.junit.jupiter.api.Test;

class PersonalityTest {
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
		for (Personality personality : Personality.values()) {
			for (Reason reason : Reason.values()) {
				assertFalse(personality.allows(reason, CREEPER, true), personality + " " + reason);
			}
		}
	}

	@Test
	void normalAllowsEverythingElse() {
		for (Reason reason : Reason.values()) {
			assertTrue(Personality.NORMAL.allows(reason, HOSTILE, false));
			assertTrue(Personality.NORMAL.allows(reason, PASSIVE, false));
			assertTrue(Personality.NORMAL.allows(reason, PLAYER, false));
			assertTrue(Personality.NORMAL.allows(reason, TINY_SLIME, false));
		}
	}

	@Test
	void timidFightsOnlyOnCommandAgainstPassiveMobs() {
		assertTrue(Personality.TIMID.allows(Reason.COMMAND, PASSIVE, false));
		assertFalse(Personality.TIMID.allows(Reason.COMMAND, HOSTILE, false));
		assertFalse(Personality.TIMID.allows(Reason.OWNER_HURT_BY, HOSTILE, false));
		assertFalse(Personality.TIMID.allows(Reason.PROXIMITY, HOSTILE, false));
		assertFalse(Personality.TIMID.allows(Reason.HURT_BY, HOSTILE, false));
	}

	@Test
	void timidFightsBackOnlyWhenCornered() {
		assertTrue(Personality.TIMID.allows(Reason.HURT_BY, HOSTILE, true));
		assertFalse(Personality.TIMID.allows(Reason.OWNER_HURT_BY, HOSTILE, true));
	}

	@Test
	void cautiousProtectsAndFightsBackButNeverStartsAFight() {
		assertTrue(Personality.CAUTIOUS.allows(Reason.OWNER_HURT_BY, HOSTILE, false));
		assertTrue(Personality.CAUTIOUS.allows(Reason.HURT_BY, HOSTILE, false));
		assertFalse(Personality.CAUTIOUS.allows(Reason.PROXIMITY, HOSTILE, false));
		assertTrue(Personality.CAUTIOUS.allows(Reason.COMMAND, PASSIVE, false));
		assertFalse(Personality.CAUTIOUS.allows(Reason.COMMAND, HOSTILE, false));
	}

	@Test
	void timidAndCautiousNeverTargetASkeleton() {
		for (Reason reason : Reason.values()) {
			assertFalse(Personality.TIMID.allows(reason, SKELETON, true));
			assertFalse(Personality.CAUTIOUS.allows(reason, SKELETON, true));
		}
		assertTrue(Personality.GALLANT.allows(Reason.OWNER_HURT_BY, SKELETON, false));
	}

	@Test
	void gallantScansOnlyHostilesThatTargetSomeone() {
		assertTrue(Personality.GALLANT.allows(Reason.PROXIMITY, HOSTILE, false));
		assertFalse(Personality.GALLANT.allows(Reason.PROXIMITY, HOSTILE_IDLE, false));
		assertFalse(Personality.GALLANT.allows(Reason.PROXIMITY, PASSIVE, false));
		assertFalse(Personality.GALLANT.allows(Reason.PROXIMITY, PLAYER, false));
	}

	@Test
	void gallantRefusesATinySlimeForEveryReason() {
		for (Reason reason : Reason.values()) {
			assertFalse(Personality.GALLANT.allows(reason, TINY_SLIME, false), reason.toString());
			assertTrue(Personality.AGGRESSIVE.allows(reason, TINY_SLIME, false) || reason == Reason.PROXIMITY);
		}
		assertTrue(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, TINY_SLIME, false));
	}

	@Test
	void aggressiveScansEveryHostileMob() {
		assertTrue(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, HOSTILE, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, HOSTILE_IDLE, false));
		assertFalse(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, PASSIVE, false));
		assertFalse(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, PLAYER, false));
	}

	@Test
	void aggressiveSkipsACalmPiglinOnlyForTheScan() {
		assertFalse(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, CALM_PIGLIN, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.COMMAND, CALM_PIGLIN, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.HURT_BY, CALM_PIGLIN, false));
	}

	@Test
	void aggressiveSkipsATaggedMobOnlyForTheScan() {
		assertFalse(Personality.AGGRESSIVE.allows(Reason.PROXIMITY, IGNORED, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.COMMAND, IGNORED, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.HURT_BY, IGNORED, false));
		assertTrue(Personality.AGGRESSIVE.allows(Reason.OWNER_HURT_BY, IGNORED, false));
	}

	@Test
	void gallantSkipsATaggedMobOnlyForTheScan() {
		Target tagged = new Target(false, false, true, false, false, false, false, true, Threat.OWNER);
		assertFalse(Personality.GALLANT.allows(Reason.PROXIMITY, tagged, false));
		assertTrue(Personality.GALLANT.allows(Reason.COMMAND, tagged, false));
		assertTrue(Personality.GALLANT.allows(Reason.OWNER_HURT_BY, tagged, false));
	}

	@Test
	void gallantRanksTheOwnerThenTheWolfThenAnAlly() {
		assertTrue(Personality.GALLANT.rank(Threat.OWNER) < Personality.GALLANT.rank(Threat.SELF));
		assertTrue(Personality.GALLANT.rank(Threat.SELF) < Personality.GALLANT.rank(Threat.ALLY));
		assertTrue(Personality.GALLANT.rank(Threat.ALLY) < Personality.GALLANT.rank(Threat.NONE));
	}

	@Test
	void aggressiveRanksTheWolfThenTheOwnerThenAnAllyThenNobody() {
		assertTrue(Personality.AGGRESSIVE.rank(Threat.SELF) < Personality.AGGRESSIVE.rank(Threat.OWNER));
		assertTrue(Personality.AGGRESSIVE.rank(Threat.OWNER) < Personality.AGGRESSIVE.rank(Threat.ALLY));
		assertTrue(Personality.AGGRESSIVE.rank(Threat.ALLY) < Personality.AGGRESSIVE.rank(Threat.NONE));
	}

	@Test
	void childOfEqualParentsKeepsTheirPersonality() {
		for (Personality personality : Personality.values()) {
			assertEquals(personality, Personality.blend(personality, personality, true));
			assertEquals(personality, Personality.blend(personality, personality, false));
		}
	}

	@Test
	void childOfParentsWithAMiddleGetsTheMiddle() {
		assertEquals(Personality.CAUTIOUS, Personality.blend(Personality.TIMID, Personality.NORMAL, true));
		assertEquals(Personality.NORMAL, Personality.blend(Personality.CAUTIOUS, Personality.GALLANT, false));
		assertEquals(Personality.GALLANT, Personality.blend(Personality.NORMAL, Personality.AGGRESSIVE, false));
	}

	@Test
	void childOfAdjacentParentsGetsOneOfThem() {
		assertEquals(Personality.TIMID, Personality.blend(Personality.TIMID, Personality.CAUTIOUS, false));
		assertEquals(Personality.CAUTIOUS, Personality.blend(Personality.CAUTIOUS, Personality.TIMID, true));
		assertEquals(Personality.GALLANT, Personality.blend(Personality.GALLANT, Personality.NORMAL, true));
	}

	@Test
	void childOfFarParentsWithoutAMiddleGetsOneOfTheTwoMiddles() {
		assertEquals(Personality.CAUTIOUS, Personality.blend(Personality.TIMID, Personality.GALLANT, false));
		assertEquals(Personality.NORMAL, Personality.blend(Personality.TIMID, Personality.GALLANT, true));
	}

	@Test
	void randomPicksByIndex() {
		assertEquals(Personality.TIMID, Personality.random(0));
		assertEquals(Personality.AGGRESSIVE, Personality.random(4));
	}

	@Test
	void labelIsCapitalized() {
		assertEquals("Timid", Personality.TIMID.label());
		assertEquals("Aggressive", Personality.AGGRESSIVE.label());
	}

	@Test
	void idRoundTripsAndUnknownIdIsNormal() {
		for (Personality personality : Personality.values()) {
			assertEquals(personality, Personality.byId(personality.id()));
		}
		assertEquals(Personality.NORMAL, Personality.byId("nonsense"));
		assertEquals(Personality.NORMAL, Personality.byId(null));
	}
}
