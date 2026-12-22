// A wolf with a chest eats food from the chest. A port of EntityAIWolfEatFromPack of the 1.12.2 mod.
// The wolf picks the food that matches its need best. It eats for 32 ticks, then it gets the food value.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AutoEat {
	private static final int EAT_TICKS = 32;

	private AutoEat() {
	}

	/** Runs once per tick on a server for a tamed wolf. */
	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		// The food of a meal from the ground is in the main hand. WildWolfFoodGoal owns that meal.
		if (data.mouthFood.held()) {
			return;
		}
		if (WolfConfig.autoEat && !data.swapped && mouthMeal(wolf, level, data)) {
			return;
		}
		if (!WolfConfig.autoEat || !data.hasChest()) {
			cancel(wolf);
			return;
		}
		if (data.swapped && data.eatItem == null) {
			// The game saved the wolf in a meal. Give the main hand item back.
			restore(wolf, data);
		}
		if (data.eatCooldown > 0) {
			--data.eatCooldown;
		}
		// A wolf eats in a fight too. EatStrafeGoal then moves it to the side and back while it eats.
		if (data.eatItem != null) {
			eat(wolf, level, data);
			return;
		}
		if (data.eatCooldown > 0 || data.inventory().isOpen()) {
			return;
		}
		ItemStack food = pick(wolf, data);
		if (!food.isEmpty()) {
			data.eatItem = food.getItem();
			// The food goes into the main hand, so every client sees it there. The main hand item waits in the stash.
			data.stash = wolf.getMainHandItem().copy();
			data.swapped = true;
			wolf.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(data.eatItem));
			data.eatTime = EAT_TICKS;
			data.eatCooldown = EAT_TICKS + wolf.getRandom().nextInt(EAT_TICKS);
		}
	}

	/**
	 * Food that a player put in the main hand of the wolf. The wolf eats it, with or without a chest. The meal takes the
	 * same time as a meal from the chest, and the wolf leaves it for an open menu or a changed hand. Returns true while
	 * the meal runs or starts, so the chest meal waits.
	 */
	private static boolean mouthMeal(Wolf wolf, ServerLevel level, WolfData data) {
		ItemStack hand = wolf.getMainHandItem();
		FoodProperties food = hand.get(DataComponents.FOOD);
		if (data.mouthMeal) {
			if (data.inventory().isOpen() || food == null || !hand.is(data.eatItem)) {
				data.mouthMeal = false;
				data.eatItem = null;
				data.eatTime = 0;
				data.eatCooldown = EAT_TICKS;
				return false;
			}
			--data.eatTime;
			if (data.eatTime % 4 == 0 && data.eatTime > 0) {
				for (int i = 0; i < 3; i++) {
					particle(wolf, level, data.eatItem);
				}
				wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F,
					(wolf.getRandom().nextFloat() - wolf.getRandom().nextFloat()) * 0.2F + 1.0F);
			}
			if (data.eatTime <= 0) {
				data.mouthMeal = false;
				data.eatItem = null;
				apply(wolf, data, food);
				applyConsumeEffects(wolf, level, hand);
				hand.shrink(1);
				data.eatCooldown = EAT_TICKS;
			}
			return true;
		}
		if (data.eatItem != null || food == null || !wolf.isFood(hand) || data.inventory().isOpen()
			|| data.eatCooldown > 0) {
			return false;
		}
		data.mouthMeal = true;
		data.eatItem = hand.getItem();
		data.eatTime = EAT_TICKS;
		return true;
	}

	private static void eat(Wolf wolf, ServerLevel level, WolfData data) {
		--data.eatTime;
		if (data.eatTime % 4 == 0 && data.eatTime > 0) {
			for (int i = 0; i < 3; i++) {
				particle(wolf, level, data.eatItem);
			}
			wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F,
				(wolf.getRandom().nextFloat() - wolf.getRandom().nextFloat()) * 0.2F + 1.0F);
		}
		if (data.eatTime > 0) {
			return;
		}
		Item item = data.eatItem;
		data.eatItem = null;
		restore(wolf, data);
		SimpleContainer carried = data.carried();
		for (int slot = 0; slot < carried.getContainerSize(); slot++) {
			ItemStack stack = carried.getItem(slot);
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (stack.is(item) && food != null) {
				apply(wolf, data, food);
				applyConsumeEffects(wolf, level, stack);
				stack.shrink(1);
				data.carried().setChanged();
				return;
			}
		}
	}

	/** Ends a meal at once, and gives the main hand item back. Safe to call if the wolf does not eat. */
	public static void cancel(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		data.eatItem = null;
		data.eatTime = 0;
		data.mouthMeal = false;
		restore(wolf, data);
	}

	private static void restore(Wolf wolf, WolfData data) {
		if (data.swapped) {
			wolf.setItemSlot(EquipmentSlot.MAINHAND, data.stash);
			data.stash = ItemStack.EMPTY;
			data.swapped = false;
		}
	}

	/**
	 * Spawns 1 item particle. This is the position and velocity code of the 1.12.2 mod (WolfEatMessage). It is also the
	 * code of the vanilla player eat particles. It picks a random point in front of the eyes and turns it by the pitch and
	 * yaw.
	 */
	public static void particle(Wolf wolf, ServerLevel level, Item item) {
		RandomSource random = wolf.getRandom();
		float pitch = -wolf.getXRot() * (float) (Math.PI / 180.0);
		// The head turns in relation to the body, and the snout follows the head.
		float yaw = -wolf.getYHeadRot() * (float) (Math.PI / 180.0);
		Vec3 velocity = new Vec3((random.nextFloat() - 0.5D) * 0.1D, random.nextFloat() * 0.1D + 0.1D, 0.0D)
			.xRot(pitch).yRot(yaw);
		// The 1.12.2 values were y -0.3 to -0.9 and z 0.6. A wolf has its snout higher and further ahead than a player.
		Vec3 position = new Vec3((random.nextFloat() - 0.5D) * 0.3D, -random.nextFloat() * 0.3D - 0.15D, 0.75D)
			.xRot(pitch).yRot(yaw).add(wolf.getX(), wolf.getEyeY(), wolf.getZ());
		// A count of 0 makes the delta the velocity of the particle.
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item), position.x, position.y, position.z, 0,
			velocity.x, velocity.y, velocity.z, 1.0D);
	}

	/**
	 * Applies the consume effects of the food, such as the hunger of rotten flesh or the regeneration of a golden apple.
	 * Each effect rolls its own chance, as in vanilla. The effects apply to the wolf in the same way as to a player.
	 */
	public static void applyConsumeEffects(Wolf wolf, Level level, ItemStack stack) {
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);
		if (consumable != null) {
			for (ConsumeEffect effect : consumable.onConsumeEffects()) {
				effect.apply(level, stack, wolf);
			}
		}
	}

	/** Adds the food value. Without hunger the food heals the wolf directly. */
	public static void apply(Wolf wolf, WolfData data, FoodProperties food) {
		if (WolfConfig.hunger) {
			data.hunger.addStats(food.nutrition(), food.saturation());
		} else {
			wolf.heal(food.nutrition());
		}
	}

	/**
	 * True if a tamed wolf needs food. With hunger, the wolf needs food if it misses 2 or more food points, or if it is
	 * hurt and has no saturation. Without hunger, it is hurt.
	 */
	public static boolean needsFood(Wolf wolf, WolfData data) {
		float damage = wolf.getMaxHealth() - wolf.getHealth();
		if (!WolfConfig.hunger) {
			return damage >= 1.0F;
		}
		return Hunger.MAX - data.hunger.level() >= 2 || (damage >= 1.0F && data.hunger.saturation() < 1.0F);
	}

	/** The chest food with a heal value closest to the damage of the wolf, or an empty stack if none fits. */
	private static ItemStack pick(Wolf wolf, WolfData data) {
		float damage = wolf.getMaxHealth() - wolf.getHealth();
		int missing = Hunger.MAX - data.hunger.level();
		// With hunger on, the wolf eats if it misses 2 or more food points, or if it is hurt and has no saturation.
		// Extra nutrition only caps at the maximum, so food is never too big. The closest food to the need is first.
		boolean needed = WolfConfig.hunger
			? missing >= 2 || (damage >= 1.0F && data.hunger.saturation() < 1.0F)
			: damage >= 1.0F;
		float target = WolfConfig.hunger ? missing : damage;
		ItemStack best = ItemStack.EMPTY;
		float bestGap = Float.MAX_VALUE;
		SimpleContainer carried = data.carried();
		for (int slot = 0; slot < carried.getContainerSize(); slot++) {
			ItemStack stack = carried.getItem(slot);
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (stack.isEmpty() || food == null || !wolf.isFood(stack)) {
				continue;
			}
			if (WolfConfig.hunger && missing <= 0 && !food.canAlwaysEat()) {
				continue;
			}
			boolean wasted = !WolfConfig.hunger && food.nutrition() > damage;
			float gap = Math.abs(target - food.nutrition());
			if (needed && !wasted && gap < bestGap) {
				best = stack;
				bestGap = gap;
			}
		}
		return best;
	}
}
