// The shield of a wolf. The shield is the off hand item or the main hand item, and it lies on the back of the wolf. It
// always blocks damage from behind, blocks 25% of the damage from the sides and 5% of the damage from the front.
// Vanilla blocking needs a used item and a front angle, so a wolf uses this class instead. The totem needs no code
// here. The vanilla totem check reads both hands, and the off hand of the wolf is one of them.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;

public final class WolfShield {
	private WolfShield() {
	}

	/**
	 * The damage that the shield of the wolf blocks. Zero if the wolf has no shield, the damage bypasses the shield, the
	 * damage has no direction, or the chance roll for the direction fails. The shield loses durability and plays its block
	 * sound.
	 */
	public static float block(Wolf wolf, ServerLevel level, DamageSource source, float damage) {
		EquipmentSlot slot = WolfGear.shieldSlot(wolf);
		if (slot == null) {
			return 0.0F;
		}
		ItemStack shield = wolf.getItemBySlot(slot);
		BlocksAttacks blocks = shield.get(DataComponents.BLOCKS_ATTACKS);
		if (damage <= 0.0F || blocks == null || blocks.bypassedBy().map(t -> t.contains(source.typeHolder())).orElse(false)) {
			return 0.0F;
		}
		if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
			return 0.0F;
		}
		Vec3 position = source.getSourcePosition();
		if (position == null) {
			// Damage without a position, such as hunger, has no direction. The shield does not block it.
			return 0.0F;
		}
		// The shield lies on the back. An attack from behind is always blocked. The shield blocks a side attack and a front
		// attack by chance. The roll decides. The vanilla angle check of the shield is not used, so the angle is 0.
		if (wolf.getRandom().nextFloat() >= blockChance(angleFromBack(wolf, position))) {
			return 0.0F;
		}
		float blocked = blocks.resolveBlockedDamage(source, damage, 0.0);
		if (blocked <= 0.0F) {
			return 0.0F;
		}
		// Every block wears the shield by at least 1. The vanilla function gives 0 for a small hit.
		int itemDamage = Math.max(1, blocks.itemDamage().apply(blocked));
		shield.hurtAndBreak(itemDamage, wolf, slot);
		blocks.onBlocked(level, wolf);
		return blocked;
	}

	/** Attacks up to this angle from the back come from behind. */
	static final double BACK_ANGLE = Math.toRadians(60.0);
	/** Attacks from this angle from the back or more come from the front. */
	static final double FRONT_ANGLE = Math.toRadians(120.0);
	static final float BACK_CHANCE = 1.0F;
	static final float SIDE_CHANCE = 0.25F;
	static final float FRONT_CHANCE = 0.05F;

	/** The chance that the shield blocks an attack from this angle from the back, in radians. */
	static float blockChance(double angleFromBack) {
		if (angleFromBack <= BACK_ANGLE) {
			return BACK_CHANCE;
		}
		return angleFromBack >= FRONT_ANGLE ? FRONT_CHANCE : SIDE_CHANCE;
	}

	/**
	 * The angle in radians between the direction from the back of the wolf and the direction to the source. Zero is an
	 * attack from straight behind. A source without a position, such as hunger, counts as the front.
	 */
	static double angleFromBack(Wolf wolf, Vec3 sourcePosition) {
		if (sourcePosition == null) {
			return Math.PI;
		}
		Vec3 to = sourcePosition.subtract(wolf.position());
		return angleFromBack(wolf.yBodyRot, to.x, to.z);
	}

	/** The same angle from the body yaw in degrees and the horizontal offset to the source. */
	static double angleFromBack(float bodyYawDegrees, double dx, double dz) {
		double yaw = Math.toRadians(bodyYawDegrees);
		// The view vector of a body yaw is (-sin, cos). The back is the opposite direction.
		double backX = Math.sin(yaw);
		double backZ = -Math.cos(yaw);
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length < 1.0E-6) {
			return 0.0;
		}
		double dot = (dx * backX + dz * backZ) / length;
		return Math.acos(Math.max(-1.0, Math.min(1.0, dot)));
	}
}
