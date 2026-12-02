// A wolf with a chest eats food from the chest. A port of EntityAIWolfEatFromPack of the 1.12.2 mod.
// The wolf picks the food that matches its need best. It eats for 32 ticks, then it gets the food value.
package dev.satyrn.wolfarmor.storage;

import dev.satyrn.wolfarmor.config.WolfConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.phys.Vec3;

public final class WolfAutoEat {
	private static final int EAT_TICKS = 32;
	private static final int DANGER_COOLDOWN = 40;
	private static final int DANGER_MEMORY = 100;
	private static final double DANGER_RANGE = 8.0D;

	private WolfAutoEat() {
	}

	/** Runs once per tick on a server for a tamed wolf. */
	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		if (!WolfConfig.autoEat || !data.chest) {
			cancel(wolf);
			return;
		}
		if (data.swapped && data.eatItem == null) {
			// The wolf was saved in a meal. Give the main hand item back.
			restore(wolf, data);
		}
		if (data.eatCooldown > 0) {
			--data.eatCooldown;
		}
		// One danger check each 10 ticks. A meal starts and stops by this same value. If a start used a newer value
		// than the stop, the wolf would start a meal and stop it again and again.
		if (wolf.tickCount % 10 == 0) {
			data.danger = inDanger(wolf, level);
		}
		if (data.eatItem != null) {
			if (data.danger) {
				// The wolf leaves the food and keeps it. It may try again after 2 seconds.
				cancel(wolf);
				data.eatCooldown = DANGER_COOLDOWN;
				return;
			}
			eat(wolf, level, data);
			return;
		}
		if (data.eatCooldown > 0 || wolf.hurtTime > 0 || data.inventory.isOpen()
			|| data.danger) {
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
		for (int slot = 0; slot < data.inventory.getContainerSize(); slot++) {
			ItemStack stack = data.inventory.getItem(slot);
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (stack.is(item) && food != null) {
				apply(wolf, data, food);
				applyConsumeEffects(wolf, level, stack);
				stack.shrink(1);
				data.inventory.setChanged();
				return;
			}
		}
	}

	/** True if the wolf fights, was hurt by a mob in the last 5 seconds, or has a hostile mob within 8 blocks. */
	private static boolean inDanger(Wolf wolf, ServerLevel level) {
		if (wolf.getTarget() != null) {
			return true;
		}
		if (wolf.getLastHurtByMob() != null && wolf.tickCount - wolf.getLastHurtByMobTimestamp() < DANGER_MEMORY) {
			return true;
		}
		return !level.getEntitiesOfClass(Mob.class, wolf.getBoundingBox().inflate(DANGER_RANGE),
			mob -> mob instanceof Enemy && mob.isAlive()).isEmpty();
	}

	/** Ends a meal at once, and gives the main hand item back. Safe to call if the wolf does not eat. */
	public static void cancel(Wolf wolf) {
		WolfData data = WolfStorage.of(wolf);
		data.eatItem = null;
		data.eatTime = 0;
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
	 * Spawns 1 item particle. This is the position and velocity code of the 1.12.2 mod (WolfEatMessage), which is also
	 * the code of the vanilla player eat particles: a random point in front of the eyes, turned by the pitch and yaw.
	 */
	static void particle(Wolf wolf, ServerLevel level, Item item) {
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
	 * True if a tamed wolf needs food: with hunger, it misses 2 or more food points or it is hurt and has no saturation.
	 * Without hunger, it is hurt.
	 */
	static boolean needsFood(Wolf wolf, WolfData data) {
		float damage = wolf.getMaxHealth() - wolf.getHealth();
		if (!WolfConfig.hunger) {
			return damage >= 1.0F;
		}
		return WolfHunger.MAX - data.hunger.level() >= 2 || (damage >= 1.0F && data.hunger.saturation() < 1.0F);
	}

	/** The chest food with a heal value closest to the damage of the wolf, or an empty stack if none fits. */
	private static ItemStack pick(Wolf wolf, WolfData data) {
		float damage = wolf.getMaxHealth() - wolf.getHealth();
		int missing = WolfHunger.MAX - data.hunger.level();
		// With hunger on, the wolf eats if it misses 2 or more food points, or if it is hurt and has no saturation.
		// Extra nutrition only caps at the maximum, so food is never too big. The closest food to the need is first.
		boolean needed = WolfConfig.hunger
			? missing >= 2 || (damage >= 1.0F && data.hunger.saturation() < 1.0F)
			: damage >= 1.0F;
		float target = WolfConfig.hunger ? missing : damage;
		ItemStack best = ItemStack.EMPTY;
		float bestGap = Float.MAX_VALUE;
		for (int slot = 0; slot < data.inventory.getContainerSize(); slot++) {
			ItemStack stack = data.inventory.getItem(slot);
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
