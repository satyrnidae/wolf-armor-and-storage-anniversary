// The shield of a wolf. The shield is the off hand item or the main hand item, and it lies on the back of the wolf, so it blocks damage that
// comes from behind. Vanilla blocking needs a used item and a front angle, so a wolf uses this class instead.
// The totem needs no code here: the vanilla totem check reads both hands, and the off hand of the wolf is one of them.
package dev.satyrn.wolfarmor.storage;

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
	 * The damage that the shield of the wolf blocks. Zero if the wolf has no shield, the shield is bypassed, or the
	 * attack does not come from behind. The shield loses durability and plays its block sound.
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
		float blocked = blocks.resolveBlockedDamage(source, damage, angleFromBack(wolf, source.getSourcePosition()));
		if (blocked <= 0.0F) {
			return 0.0F;
		}
		int itemDamage = blocks.itemDamage().apply(blocked);
		if (itemDamage > 0) {
			shield.hurtAndBreak(itemDamage, wolf, slot);
		}
		blocks.onBlocked(level, wolf);
		return blocked;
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
