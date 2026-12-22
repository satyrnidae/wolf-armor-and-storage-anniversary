// Reads the facts about a wolf and a possible target from the game entities, and asks Personality if the wolf may
// take the target. The Creeper rule holds for every wolf. The personality applies to a tamed adult wolf only.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.tags.WolfArmorEntityTags;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Reason;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Target;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality.Threat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;

public final class Targeting {
	/** An attack of the owner counts as a command for this many ticks. */
	private static final int COMMAND_TICKS = 100;

	/** True if the target is in the ignore tag of the personality of the wolf. Other personalities have no tag. */
	public static boolean ignores(Wolf wolf, LivingEntity target) {
		return switch (personality(wolf)) {
			case AGGRESSIVE -> target.is(WolfArmorEntityTags.AGGRESSIVE_WOLF_DOES_NOT_INITIATE_ATTACK);
			case GALLANT -> target.is(WolfArmorEntityTags.GALLANT_WOLF_DOES_NOT_INITIATE_ATTACK);
			case TIMID -> target.is(WolfArmorEntityTags.TIMID_WOLF_DOES_NOT_EVADE);
			default -> false;
		};
	}

	private Targeting() {
	}

	/** True if the personality of the wolf applies. It applies to a tamed adult wolf, if the config allows it. */
	public static boolean applies(Wolf wolf) {
		return WolfConfig.personalities && wolf.isTame() && !wolf.isBaby();
	}

	/** The personality that rules the wolf now. A wild wolf and a pup are normal. */
	public static Personality personality(Wolf wolf) {
		return applies(wolf) ? WolfHooks.of(wolf).personality : Personality.NORMAL;
	}

	/** True if a timid wolf has no way to run away. It is leashed or sitting, or the flight goal found no path. */
	public static boolean cornered(Wolf wolf) {
		return wolf.isLeashed() || wolf.isInSittingPose()
			|| WolfHooks.of(wolf).corneredUntil > wolf.level().getGameTime();
	}

	/** True if the wolf may take the target. The reason comes from the way that the target relates to the wolf. */
	public static boolean allows(Wolf wolf, LivingEntity target) {
		return allows(wolf, target, reason(wolf, target));
	}

	public static boolean allows(Wolf wolf, LivingEntity target, Reason reason) {
		if (target instanceof Creeper) {
			return false;
		}
		Personality personality = personality(wolf);
		if (personality == Personality.NORMAL) {
			return true;
		}
		LivingEntity owner = wolf.getOwner();
		if (owner != null && !wolf.wantsToAttack(target, owner)) {
			return false;
		}
		return personality.allows(reason, describe(wolf, target), cornered(wolf));
	}

	/**
	 * Finds why the wolf got the target. A target that the owner attacked is a command. A target that hurt the owner is
	 * owner protection. A target that hurt the wolf is a revenge. Any other target is a find of the wolf itself.
	 */
	static Reason reason(Wolf wolf, LivingEntity target) {
		LivingEntity owner = wolf.getOwner();
		if (owner != null) {
			if (owner.getLastHurtMob() == target && owner.tickCount - owner.getLastHurtMobTimestamp() < COMMAND_TICKS) {
				return Reason.COMMAND;
			}
			if (owner.getLastHurtByMob() == target) {
				return Reason.OWNER_HURT_BY;
			}
		}
		return wolf.getLastHurtByMob() == target ? Reason.HURT_BY : Reason.PROXIMITY;
	}

	/** The facts about the target that the rules need. */
	public static Target describe(Wolf wolf, LivingEntity target) {
		boolean player = target instanceof Player;
		boolean hostile = isHostile(wolf, target);
		return new Target(
			target instanceof Creeper,
			target instanceof AbstractSkeleton,
			hostile,
			target instanceof Mob && !hostile,
			player,
			target instanceof Slime slime && slime.getSize() == 1,
			target instanceof NeutralMob neutral && !neutral.isAngry(),
			ignores(wolf, target),
			threat(wolf, target));
	}

	/** A hostile mob is an Enemy, or a mob that is angry at the owner or at the wolf. */
	public static boolean isHostile(Wolf wolf, LivingEntity target) {
		if (target instanceof Player) {
			return false;
		}
		if (target instanceof Enemy) {
			return true;
		}
		if (target instanceof NeutralMob neutral && wolf.level() instanceof ServerLevel level) {
			LivingEntity owner = wolf.getOwner();
			return neutral.isAngryAt(wolf, level) || owner != null && neutral.isAngryAt(owner, level);
		}
		return false;
	}

	/** Whom the target attacks now. */
	static Threat threat(Wolf wolf, LivingEntity target) {
		if (!(target instanceof Mob mob) || mob.getTarget() == null) {
			return Threat.NONE;
		}
		LivingEntity victim = mob.getTarget();
		if (victim == wolf) {
			return Threat.SELF;
		}
		LivingEntity owner = wolf.getOwner();
		if (victim == owner) {
			return Threat.OWNER;
		}
		return isAlly(wolf, owner, victim) ? Threat.ALLY : Threat.NONE;
	}

	/** An ally is a tamed wolf of the same owner, or a player that the owner cannot harm. */
	static boolean isAlly(Wolf wolf, LivingEntity owner, LivingEntity other) {
		if (other instanceof Wolf pack) {
			return pack != wolf && pack.isTame() && owner != null && pack.getOwner() == owner;
		}
		return other instanceof Player player && owner instanceof Player ownerPlayer && player != ownerPlayer
			&& !ownerPlayer.canHarmPlayer(player);
	}

	/** True if a hit from a wolf of the same owner is not an attack on this wolf. */
	public static boolean ignoresAttacker(Wolf wolf, LivingEntity hurtBy) {
		return hurtBy instanceof Wolf other && wolf != other && wolf.isTame() && wolf.getOwner() != null
			&& wolf.getOwner() == other.getOwner();
	}

	/** Turns a tamed wolf in a fight to the last entity that hurt it, if the wolf may take that entity. */
	public static void retarget(Wolf wolf, LivingEntity hurtBy) {
		if (hurtBy != null && hurtBy.isAlive() && !wolf.level().isClientSide() && wolf.isTame()
			&& !wolf.isOrderedToSit() && wolf.getOwner() != null && hurtBy != wolf && hurtBy != wolf.getOwner()
			&& wolf.getTarget() != hurtBy && wolf.wantsToAttack(hurtBy, wolf.getOwner())
			&& wolf.level() instanceof ServerLevel level
			&& TargetingConditions.forCombat().ignoreLineOfSight().test(level, wolf, hurtBy)) {
			wolf.setTarget(hurtBy);
		}
	}

	/** The rank of a mob for the wolf. A lower number comes first. */
	public static int rank(Wolf wolf, LivingEntity mob) {
		return personality(wolf).rank(threat(wolf, mob));
	}
}
