// Checks the food in the main hand of a wolf that eats from the ground. A fake hand stands in for the wolf, and a string
// stands in for the item stack, so the test needs no world and no game bootstrap.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WolfMouthFoodTest {
	private static final class FakeHand implements WolfMouthFood.Hand<String> {
		String stack;
		float dropChance = 0.085F;

		@Override
		public boolean isEmpty() {
			return this.stack == null;
		}

		@Override
		public boolean holds(String food) {
			return food.equals(this.stack);
		}

		@Override
		public void put(String food) {
			this.stack = food;
			this.dropChance = 0.0F;
		}

		@Override
		public void empty() {
			this.stack = null;
			this.dropChance = 0.085F;
		}
	}

	@Test
	void holdShowsTheFoodAndReleaseClearsIt() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		assertEquals("beef", hand.stack);
		assertEquals(0.0F, hand.dropChance);
		mouth.release(hand);
		assertNull(hand.stack);
		assertEquals(0.085F, hand.dropChance);
	}

	@Test
	void stoppedMealClearsAtOnce() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		mouth.release(hand);
		mouth.release(hand);
		assertNull(hand.stack);
		assertFalse(mouth.held());
	}

	@Test
	void aWeaponInTheHandStaysAndIsNeverCleared() {
		FakeHand hand = new FakeHand();
		hand.stack = "sword";
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		assertEquals("sword", hand.stack);
		assertFalse(mouth.held());
		mouth.release(hand);
		assertEquals("sword", hand.stack);
	}

	@Test
	void saveSeesAnEmptyHandAndTheMealResumes() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		mouth.beforeSave(hand);
		assertNull(hand.stack);
		mouth.afterSave(hand);
		assertEquals("beef", hand.stack);
		assertTrue(mouth.held());
	}

	@Test
	void releaseKeepsWhatAPlayerPutInTheHand() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		hand.stack = "sword";
		assertTrue(mouth.taken(hand));
		assertFalse(mouth.release(hand));
		assertFalse(mouth.held());
		assertEquals("sword", hand.stack);
	}

	@Test
	void releaseReportsATakenFoodWithAnEmptyHand() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		hand.stack = null;
		assertFalse(mouth.release(hand));
	}

	@Test
	void saveKeepsWhatAPlayerPutInTheHand() {
		FakeHand hand = new FakeHand();
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.hold(hand, "beef");
		hand.stack = "sword";
		mouth.beforeSave(hand);
		assertEquals("sword", hand.stack);
		mouth.afterSave(hand);
		assertEquals("sword", hand.stack);
	}

	@Test
	void saveWithoutMealChangesNothing() {
		FakeHand hand = new FakeHand();
		hand.stack = "sword";
		WolfMouthFood<String> mouth = new WolfMouthFood<>();
		mouth.beforeSave(hand);
		assertEquals("sword", hand.stack);
		mouth.afterSave(hand);
		assertEquals("sword", hand.stack);
	}
}
