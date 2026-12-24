// Wolf mending. A tamed wolf with a damaged Mending item takes experience orbs and repairs the item. The wolf passes
// the rest to its owner. The repair uses the vanilla REPAIR_WITH_XP effect, so modded enchantments work too. The
// decisions are plain methods that JUnit tests. The orb mixin only calls this class.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mending;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

public final class Mending {
	private Mending() {
	}

	/** The result of one repair step. */
	public record Step(int repaired, int remainder) {
	}

	/** Where the experience that the wolf cannot use goes. */
	public enum Rest {
		NONE,
		OWNER,
		ORBS
	}

	/** True if a wolf takes orbs. The wolf must be tame, alive and awake, and its gear must need experience. */
	public static boolean wants(boolean tame, boolean alive, boolean sleeping, boolean needsXp) {
		return tame && alive && !sleeping && needsXp;
	}

	public static boolean wants(Wolf wolf) {
		return wants(wolf.isTame(), wolf.isAlive(), wolf.isSleeping(), needsXp(wolf));
	}

	/**
	 * One step of the vanilla repair. The stack takes the smaller of the durability that it needs and the durability
	 * that the amount gives. The remainder is the part of the amount that the repair did not use. Gives 0 repaired and
	 * the whole amount for an undamaged stack.
	 *
	 * @param amount     experience points
	 * @param damage     damage value of the stack
	 * @param durability durability that the whole amount repairs, after the enchantment effects
	 */
	public static Step repairStep(int amount, int damage, int durability) {
		int repaired = Math.min(durability, damage);
		if (repaired <= 0 || durability <= 0) {
			return new Step(0, amount);
		}
		return new Step(repaired, amount - repaired * amount / durability);
	}

	/** Chooses the target of the remainder. */
	public static Rest route(int remainder, boolean ownerOnline) {
		if (remainder <= 0) {
			return Rest.NONE;
		}
		return ownerOnline ? Rest.OWNER : Rest.ORBS;
	}

	/** The range of the orb pull, as in vanilla. */
	private static final double RANGE = 8.0;
	private static final int SEARCH_PERIOD = 10;

	/** The vanilla pull speed at a distance: (1 - distance / 8)^2 * 0.1. */
	public static double pullPower(double distance) {
		if (distance >= RANGE) {
			return 0.0;
		}
		double power = 1.0 - distance / RANGE;
		return power * power * 0.1;
	}

	/** True if the wolf is nearer to the orb than the player. The squared distances decide. Ties go to the player. */
	public static boolean wolfWins(double wolfDistanceSqr, double playerDistanceSqr) {
		return wolfDistanceSqr < playerDistanceSqr;
	}

	private static final int GATE_PERIOD = 20;
	private static final Map<ServerLevel, long[]> GATE = new WeakHashMap<>();

	/** True if the answer of the level gate is too old. */
	public static boolean gateStale(long now, long last) {
		return now - last >= GATE_PERIOD;
	}

	/**
	 * True if a loaded wolf of the level wants orbs. The level answers once every 20 ticks, so many orbs share one
	 * scan. An orb searches for a wolf only if the answer is true.
	 */
	private static boolean anyWanting(ServerLevel level) {
		long now = level.getGameTime();
		long[] gate = GATE.get(level);
		if (gate == null || gateStale(now, gate[0])) {
			boolean any = !level.getEntities(EntityTypeTest.forClass(Wolf.class),
					Mending::wants).isEmpty();
			gate = new long[] {now, any ? 1 : 0};
			GATE.put(level, gate);
		}
		return gate[1] == 1;
	}

	/** True on the ticks of an orb that search for a wolf. */
	public static boolean searchTick(int tickCount) {
		return tickCount % SEARCH_PERIOD == 0;
	}

	/**
	 * The wolf that the orb flies to, or null. The wolf of the last tick stays while it still wants orbs and stays in
	 * range. Else the orb searches for the nearest wolf every 10 ticks. A player that is nearer than the wolf keeps the
	 * orb.
	 */
	public static Wolf target(ExperienceOrb orb, Wolf previous) {
		Wolf wolf = previous;
		if (wolf == null || !wolf.isAlive() || wolf.level() != orb.level() || wolf.distanceToSqr(orb) > RANGE * RANGE
				|| !wants(wolf)) {
			wolf = null;
			if (searchTick(orb.tickCount) && orb.level() instanceof ServerLevel level && anyWanting(level)) {
				wolf = nearestWanting(orb);
			}
		}
		if (wolf == null) {
			return null;
		}
		var player = orb.level().getNearestPlayer(orb, RANGE);
		if (player != null && !player.isSpectator() && !player.isDeadOrDying()
				&& !wolfWins(wolf.distanceToSqr(orb), player.distanceToSqr(orb))) {
			return null;
		}
		return wolf;
	}

	private static Wolf nearestWanting(ExperienceOrb orb) {
		Wolf nearest = null;
		double best = Double.MAX_VALUE;
		for (Wolf wolf : orb.level().getEntitiesOfClass(Wolf.class, orb.getBoundingBox().inflate(RANGE), Mending::wants)) {
			double distance = wolf.distanceToSqr(orb);
			if (distance < best) {
				best = distance;
				nearest = wolf;
			}
		}
		return nearest;
	}

	/** Adds the vanilla pull toward the middle of the wolf box to the motion of the orb. */
	public static void pull(ExperienceOrb orb, Wolf wolf) {
		Vec3 delta = wolf.getBoundingBox().getCenter().subtract(orb.position());
		double power = pullPower(delta.length());
		orb.setDeltaMovement(orb.getDeltaMovement().add(delta.normalize().scale(power)));
	}

	/** True if the orb touches the wolf. */
	public static boolean touches(ExperienceOrb orb, Wolf wolf) {
		return orb.getBoundingBox().intersects(wolf.getBoundingBox());
	}

	/** True if the chest of the wolf repairs. An ender chest is the chest of the owner, so it does not. */
	public static boolean chestRepairs(boolean chest, ChestVariant chestVariant) {
		return chest && chestVariant == ChestVariant.PLAIN;
	}

	/** The damaged stacks in the plain chest of the wolf that have a repair enchantment. */
	private static List<ItemStack> chestStacks(Wolf wolf) {
		WolfData data = WolfHooks.of(wolf);
		List<ItemStack> stacks = new ArrayList<>();
		if (chestRepairs(data.hasChest(), ChestVariant.of(data))) {
			for (ItemStack stack : data.carried().getItems()) {
				if (stack.isDamaged() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.REPAIR_WITH_XP)) {
					stacks.add(stack);
				}
			}
		}
		return stacks;
	}

	/** True if a damaged item of the wolf has a repair enchantment. The items are the worn items and the chest. */
	public static boolean needsXp(Wolf wolf) {
		return EnchantmentHelper.getRandomItemWith(EnchantmentEffectComponents.REPAIR_WITH_XP, wolf, ItemStack::isDamaged)
				.isPresent() || !chestStacks(wolf).isEmpty();
	}

	/**
	 * Repairs the items of an entity with the vanilla algorithm. A wolf also repairs the items in its plain chest.
	 * Returns the points that the repair did not use.
	 */
	public static int absorb(LivingEntity entity, int amount) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return amount;
		}
		List<ItemStack> candidates = new ArrayList<>();
		EnchantmentHelper.getRandomItemWith(EnchantmentEffectComponents.REPAIR_WITH_XP, entity, ItemStack::isDamaged)
				.map(EnchantedItemInUse::itemStack).ifPresent(candidates::add);
		if (entity instanceof Wolf wolf) {
			candidates.addAll(chestStacks(wolf));
		}
		if (candidates.isEmpty()) {
			return amount;
		}
		ItemStack stack = candidates.get(entity.getRandom().nextInt(candidates.size()));
		int durability = EnchantmentHelper.modifyDurabilityToRepairFromXp(level, stack, amount);
		Step step = repairStep(amount, stack.getDamageValue(), durability);
		stack.setDamageValue(stack.getDamageValue() - step.repaired());
		if (entity instanceof Wolf wolf) {
			WolfHooks.of(wolf).mangudai.dirty = true;
		}
		// Vanilla recurses with the remainder after a repair, and stops after a repair of 0.
		return step.repaired() > 0 && step.remainder() > 0 ? absorb(entity, step.remainder()) : 0;
	}

	/** The online owner of the wolf, in any dimension, or null. */
	public static ServerPlayer ownerOnline(Wolf wolf) {
		EntityReference<LivingEntity> owner = wolf.getOwnerReference();
		if (owner == null || !(wolf.level() instanceof ServerLevel level)) {
			return null;
		}
		return level.getServer().getPlayerList().getPlayer(owner.getUUID());
	}

	/** True if the repair used some of the amount. A wolf that used nothing must not take the orb. */
	public static boolean used(int amount, int remainder) {
		return remainder < amount;
	}

	/**
	 * One pickup of one orb of a stack. The wolf repairs its items, then shows the take animation. The owner gets the
	 * rest, or the rest becomes new orbs if the owner is offline. Returns false and changes nothing if the wolf does not
	 * want orbs or if the repair uses none of the orb. The caller lowers the count of the orb only after a true result.
	 */
	public static boolean collect(Wolf wolf, ExperienceOrb orb) {
		if (!(wolf.level() instanceof ServerLevel level) || !wants(wolf)) {
			return false;
		}
		int remainder = absorb(wolf, orb.getValue());
		if (!used(orb.getValue(), remainder)) {
			return false;
		}
		wolf.take(orb, 1);
		ServerPlayer owner = ownerOnline(wolf);
		switch (route(remainder, owner != null)) {
			case OWNER -> {
				int rest = absorb(owner, remainder);
				if (rest > 0) {
					owner.giveExperiencePoints(rest);
				}
			}
			case ORBS -> ExperienceOrb.award(level, wolf.position(), remainder);
			case NONE -> {
			}
		}
		return true;
	}
}
