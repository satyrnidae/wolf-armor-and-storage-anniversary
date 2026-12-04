// Wolf mending. A tamed wolf with a damaged Mending item takes experience orbs and repairs the item. The wolf passes
// the rest to its owner. The repair uses the vanilla REPAIR_WITH_XP effect, so modded enchantments work too. The
// decisions are plain methods that JUnit tests. The orb mixin only calls this class.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class WolfXp {
	private WolfXp() {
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
	 * One step of the vanilla repair. The stack takes the larger of the durability that it needs and the durability that
	 * the amount gives. The remainder is the part of the amount that the repair did not use. Gives 0 repaired and the
	 * whole amount for an undamaged stack.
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

	/** True if a slot item is damaged and has an enchantment with the repair effect. Slot groups are those of vanilla. */
	public static boolean needsXp(Wolf wolf) {
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			ItemStack stack = wolf.getItemBySlot(slot);
			if (stack.isDamaged() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.REPAIR_WITH_XP)) {
				return true;
			}
		}
		return false;
	}

	/** Repairs the items of an entity with the vanilla algorithm. Returns the points that the repair did not use. */
	public static int absorb(LivingEntity entity, int amount) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return amount;
		}
		Optional<EnchantedItemInUse> selected = EnchantmentHelper.getRandomItemWith(
				EnchantmentEffectComponents.REPAIR_WITH_XP, entity, ItemStack::isDamaged);
		if (selected.isEmpty()) {
			return amount;
		}
		ItemStack stack = selected.get().itemStack();
		int durability = EnchantmentHelper.modifyDurabilityToRepairFromXp(level, stack, amount);
		Step step = repairStep(amount, stack.getDamageValue(), durability);
		stack.setDamageValue(stack.getDamageValue() - step.repaired());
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

	/**
	 * One pickup of one orb of a stack. The wolf shows the take animation and repairs its items. The owner gets the rest,
	 * or the rest becomes new orbs if the owner is offline. The caller lowers the count of the orb.
	 */
	public static void collect(Wolf wolf, ExperienceOrb orb) {
		if (!(wolf.level() instanceof ServerLevel level)) {
			return;
		}
		wolf.take(orb, 1);
		int remainder = absorb(wolf, orb.getValue());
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
	}
}
