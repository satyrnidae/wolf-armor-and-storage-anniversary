// The food that a wolf holds in its main hand while it eats an item from the ground. The food is a real main hand item,
// so every render layer and every display entity shows it without extra code. The food never drops and never saves.
// The class is generic over the stack type, so a test can use plain objects. A unit test cannot build an item stack.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public final class WolfMouthFood<S> {
	/** The default chance that a mob drops an equipment item. A released hand goes back to it. */
	private static final float DEFAULT_DROP_CHANCE = 0.085F;

	/** The main hand of a wolf. A fake hand replaces the wolf in tests. */
	public interface Hand<S> {
		boolean isEmpty();

		/** Puts the food in the hand. The food must never drop. */
		void put(S food);

		/** Empties the hand and restores the drop chance. */
		void empty();
	}

	private S food;

	public static Hand<ItemStack> handOf(Wolf wolf) {
		return new Hand<>() {
			@Override
			public boolean isEmpty() {
				return wolf.getMainHandItem().isEmpty();
			}

			@Override
			public void put(ItemStack stack) {
				wolf.setItemSlot(EquipmentSlot.MAINHAND, stack);
				wolf.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
			}

			@Override
			public void empty() {
				wolf.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				wolf.setDropChance(EquipmentSlot.MAINHAND, DEFAULT_DROP_CHANCE);
			}
		};
	}

	/** True while the food is in the hand. */
	public boolean held() {
		return this.food != null;
	}

	/** Puts the food in the hand. A hand that is not empty keeps its item, and the meal has no food shown. */
	public void hold(Hand<S> hand, S stack) {
		if (this.held() || !hand.isEmpty()) {
			return;
		}
		this.food = stack;
		hand.put(stack);
	}

	/** Empties the hand if it holds the food. Safe to call at any time. */
	public void release(Hand<S> hand) {
		if (this.held()) {
			hand.empty();
			this.food = null;
		}
	}

	/** Forgets the food without touching the hand. Use it after another party took the food out of the hand. */
	public void forget() {
		this.food = null;
	}

	/** Hides the food while the game saves the wolf, so the save file never keeps it. */
	public void beforeSave(Hand<S> hand) {
		if (this.held()) {
			hand.empty();
		}
	}

	/** Shows the food again after the save. */
	public void afterSave(Hand<S> hand) {
		if (this.held()) {
			hand.put(this.food);
		}
	}
}
