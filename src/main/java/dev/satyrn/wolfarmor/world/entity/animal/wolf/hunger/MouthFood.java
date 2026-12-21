// The food that a wolf holds in its main hand while it eats an item from the ground. The food is a real main hand item,
// so every render layer and every display entity shows it without extra code. The food never drops and never saves.
// The class is generic over the stack type, so a test can use plain objects. A unit test cannot build an item stack.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.GearContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public final class MouthFood<S> {
	/** The default chance that a mob drops an equipment item. A released hand goes back to it. */
	private static final float DEFAULT_DROP_CHANCE = 0.085F;

	/** The main hand of a wolf. A fake hand replaces the wolf in tests. */
	public interface Hand<S> {
		boolean isEmpty();

		/** True if the hand still holds the food that the holder put there. A player may have changed the hand. */
		boolean holds(S food);

		/** Puts the food in the hand. The food must never drop. */
		void put(S food);

		/** Empties the hand and restores the drop chance. */
		void empty();
	}

	private S food;
	private boolean hidden;

	public static Hand<ItemStack> handOf(Wolf wolf) {
		return new Hand<>() {
			@Override
			public boolean isEmpty() {
				return wolf.getMainHandItem().isEmpty();
			}

			@Override
			public boolean holds(ItemStack stack) {
				ItemStack hand = wolf.getMainHandItem();
				return !hand.isEmpty() && ItemStack.isSameItemSameComponents(hand, stack);
			}

			@Override
			public void put(ItemStack stack) {
				wolf.setItemSlot(EquipmentSlot.MAINHAND, stack);
				wolf.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
			}

			@Override
			public void empty() {
				wolf.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				// The gear container keeps the slot of a tamed wolf at the preserved chance, so the slot goes back to it.
				wolf.setDropChance(EquipmentSlot.MAINHAND,
					wolf.isTame() ? GearContainer.PRESERVED : DEFAULT_DROP_CHANCE);
			}
		};
	}

	/** True while the food is in the hand. */
	public boolean held() {
		return this.food != null;
	}

	/** True if the holder has food that a player took out of the hand. */
	public boolean taken(Hand<S> hand) {
		return this.held() && !this.hidden && !hand.holds(this.food);
	}

	/**
	 * Puts the food in the hand. The hand gets its own stack, so a player that takes the food does not change the
	 * stack of the caller. A hand that is not empty keeps its item, and the meal has no food shown.
	 */
	public void hold(Hand<S> hand, S stack) {
		if (this.held() || !hand.isEmpty()) {
			return;
		}
		this.food = stack;
		hand.put(stack);
	}

	/**
	 * Empties the hand if it still holds the food. Safe to call at any time. Returns false if a player took the food
	 * out of the hand. The hand keeps what the player put there.
	 */
	public boolean release(Hand<S> hand) {
		if (!this.held()) {
			return true;
		}
		boolean intact = !this.taken(hand);
		if (intact) {
			hand.empty();
		}
		this.food = null;
		this.hidden = false;
		return intact;
	}

	/** Hides the food while the game saves the wolf, so the save file never keeps it. */
	public void beforeSave(Hand<S> hand) {
		if (!this.held()) {
			return;
		}
		if (hand.holds(this.food)) {
			hand.empty();
			this.hidden = true;
		}
	}

	/** Shows the food again after the save, unless a player filled the hand in the meantime. */
	public void afterSave(Hand<S> hand) {
		if (this.hidden) {
			this.hidden = false;
			if (hand.isEmpty()) {
				hand.put(this.food);
			}
		}
	}
}
