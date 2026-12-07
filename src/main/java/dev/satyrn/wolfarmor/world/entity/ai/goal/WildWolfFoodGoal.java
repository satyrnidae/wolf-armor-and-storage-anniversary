// A hungry wolf walks to food that lies on the ground, picks it up and eats it. The food is mostly the meat that
// drops when a wolf kills a sheep, a rabbit or a zombie. A tamed wolf does this only if its main hand is empty and it
// needs food. Otherwise it eats from its chest.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfAutoEat;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHunger;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfMouthFood;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class WildWolfFoodGoal extends Goal {
	private static final double RANGE = 16.0D;
	private static final double REACH_SQR = 2.25D;
	private static final int EAT_TICKS = 24;

	private final Wolf wolf;
	private ItemEntity target;
	private ItemStack eating = ItemStack.EMPTY;
	private int eatTime;

	public WildWolfFoodGoal(Wolf wolf) {
		this.wolf = wolf;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean hungry() {
		WolfData data = WolfStorage.of(this.wolf);
		if (this.wolf.isTame()) {
			return WolfConfig.autoEat && this.wolf.getMainHandItem().isEmpty() && !this.wolf.isOrderedToSit()
				&& !data.inventory.isOpen() && WolfAutoEat.needsFood(this.wolf, data);
		}
		return WolfConfig.hunger && data.hunger.level() < WolfHunger.EAT_BELOW;
	}

	private boolean isFoodItem(ItemEntity entity) {
		ItemStack stack = entity.getItem();
		return entity.isAlive() && !stack.isEmpty() && stack.has(DataComponents.FOOD) && this.wolf.isFood(stack);
	}

	@Override
	public boolean canUse() {
		// A search each 10 ticks is enough.
		if (this.wolf.tickCount % 10 != 0 || !this.hungry() || this.wolf.getTarget() != null
			|| !(this.wolf.level() instanceof ServerLevel level)) {
			return false;
		}
		this.target = level.getEntitiesOfClass(ItemEntity.class, this.wolf.getBoundingBox().inflate(RANGE, 4.0D, RANGE),
			this::isFoodItem).stream().min(Comparator.comparingDouble(this.wolf::distanceToSqr)).orElse(null);
		return this.target != null;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.eatTime > 0) {
			return true;
		}
		return this.target != null && this.isFoodItem(this.target) && this.hungry() && this.wolf.getTarget() == null;
	}

	@Override
	public void start() {
		this.eatTime = 0;
		if (this.target != null) {
			this.wolf.getNavigation().moveTo(this.target, 1.1D);
		}
	}

	@Override
	public void stop() {
		// A meal that stops early still counts.
		if (this.eatTime > 0) {
			this.finish();
		}
		this.target = null;
		this.eatTime = 0;
		this.wolf.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (!(this.wolf.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.eatTime > 0) {
			WolfMouthFood<ItemStack> mouth = WolfStorage.of(this.wolf).mouthFood;
			if (mouth.taken(WolfMouthFood.handOf(this.wolf))) {
				// A player took the food out of the hand. The meal ends without a food value.
				mouth.release(WolfMouthFood.handOf(this.wolf));
				this.eating = ItemStack.EMPTY;
				this.eatTime = 0;
				return;
			}
			this.wolf.getNavigation().stop();
			if (--this.eatTime % 4 == 0 && this.eatTime > 0) {
				WolfAutoEat.particle(this.wolf, level, this.eating.getItem());
				this.wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F,
					(this.wolf.getRandom().nextFloat() - this.wolf.getRandom().nextFloat()) * 0.2F + 1.0F);
			}
			if (this.eatTime == 0) {
				this.finish();
			}
			return;
		}
		if (this.target == null) {
			return;
		}
		this.wolf.getLookControl().setLookAt(this.target);
		if (this.wolf.distanceToSqr(this.target) < REACH_SQR) {
			ItemStack stack = this.target.getItem();
			this.eating = stack.copyWithCount(1);
			stack.shrink(1);
			if (stack.isEmpty()) {
				this.target.discard();
			} else {
				this.target.setItem(stack);
			}
			this.eatTime = EAT_TICKS;
			// The food shows in the mouth for the meal. A wolf with a full main hand eats without the show.
			WolfStorage.of(this.wolf).mouthFood.hold(WolfMouthFood.handOf(this.wolf), this.eating.copy());
			this.wolf.getNavigation().stop();
		} else if (this.wolf.tickCount % 10 == 0) {
			this.wolf.getNavigation().moveTo(this.target, 1.1D);
		}
	}

	/** Gives the food value and the consume effects of the eaten food. */
	private void finish() {
		// A player may have taken the food from the hand. Then the meal gives no food value.
		boolean intact = WolfStorage.of(this.wolf).mouthFood.release(WolfMouthFood.handOf(this.wolf));
		FoodProperties food = this.eating.get(DataComponents.FOOD);
		if (intact && food != null && this.wolf.level() instanceof ServerLevel level) {
			WolfAutoEat.apply(this.wolf, WolfStorage.of(this.wolf), food);
			WolfAutoEat.applyConsumeEffects(this.wolf, level, this.eating);
		}
		this.eating = ItemStack.EMPTY;
		this.eatTime = 0;
	}
}
