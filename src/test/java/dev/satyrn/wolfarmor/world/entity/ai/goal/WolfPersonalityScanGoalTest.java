// Checks the choice between candidates of the scan. The choice is plain code, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WolfPersonalityScanGoalTest {
	private static final Map<String, Integer> RANK = Map.of("owner", 0, "self", 1, "ally", 2);
	private static final Map<String, Double> DISTANCE = Map.of("owner", 9.0, "self", 4.0, "ally", 1.0, "near", 1.0);

	@Test
	void lowestRankWinsBeforeDistance() {
		assertEquals("owner", WolfPersonalityScanGoal.choose(List.of("ally", "self", "owner"), RANK::get, DISTANCE::get, null));
	}

	@Test
	void nearestWinsInsideOneRank() {
		Map<String, Integer> same = Map.of("far", 1, "near", 1);
		Map<String, Double> distance = Map.of("far", 100.0, "near", 4.0);
		assertEquals("near", WolfPersonalityScanGoal.choose(List.of("far", "near"), same::get, distance::get, null));
	}

	@Test
	void noCandidateGivesNull() {
		assertNull(WolfPersonalityScanGoal.choose(List.<String>of(), RANK::get, DISTANCE::get, null));
	}

	@Test
	void aCurrentTargetOfTheSameRankStays() {
		// The wolf fights "self" now. "near" has the same rank, so the wolf does not switch.
		Map<String, Integer> rank = Map.of("self", 1, "near", 1);
		assertNull(WolfPersonalityScanGoal.choose(List.of("near"), rank::get, DISTANCE::get, "self"));
	}

	@Test
	void aCurrentTargetOfALowerRankGivesWay() {
		assertEquals("owner", WolfPersonalityScanGoal.choose(List.of("owner"), RANK::get, DISTANCE::get, "ally"));
	}
}
