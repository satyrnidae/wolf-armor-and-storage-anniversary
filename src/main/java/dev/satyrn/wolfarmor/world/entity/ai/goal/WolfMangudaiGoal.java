// The base goal of a wolf with a Mangudai rider. It decides when the goal runs and holds the state that every kind of
// rider needs. A subclass for each kind of rider has the fight. WolfMangudaiRangedGoal covers the riders that shoot. It
// keeps the distance from the target and strafes to the sides. WolfMangudaiSpearGoal covers the spear rider. It
// charges. The goal is off if the wolf has a weapon of its own in the main hand that is not the source of the rider.
// That wolf fights in melee as before.
package dev.satyrn.wolfarmor.world.entity.ai.goal;

import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;

import java.util.EnumSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

public abstract class WolfMangudaiGoal extends Goal {
	protected static final int PATH_TICKS = 5;
	/** The ticks between two bites of the wolf. */
	protected static final int MELEE_COOLDOWN = 20;

	protected final Wolf wolf;
	protected final WolfMoveControl control;
	protected int meleeCooldown;
	protected int pathCooldown;

	protected WolfMangudaiGoal(Wolf wolf, WolfMoveControl control) {
		this.wolf = wolf;
		this.control = control;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** True if the main hand holds a weapon that the rider does not use. */
	static boolean hasOwnWeapon(Wolf wolf, WolfData data) {
		ItemStack main = data.swapped ? data.stash : wolf.getMainHandItem();
		return !main.isEmpty() && main.has(DataComponents.WEAPON);
	}

	/** True if this goal runs the fight of the rider of the kind. */
	protected abstract boolean handles(MangudaiKind kind);

	/** Runs once each tick while the goal is on, with the target of the wolf. */
	protected abstract void fight(LivingEntity target);

	/** Sets the state of the fight when the goal starts. */
	protected void onStart() {
	}

	/** Ends the effects of the fight when the goal stops. */
	protected void onStop() {
	}

	private boolean active() {
		WolfData data = WolfStorage.of(this.wolf);
		LivingEntity target = this.wolf.getTarget();
		return data.mangudai.present() && this.handles(data.mangudai.kind)
			&& target != null && target.isAlive() && !this.wolf.isInSittingPose()
			&& !this.wolf.isPassenger() && !hasOwnWeapon(this.wolf, data);
	}

	@Override
	public boolean canUse() {
		return this.active();
	}

	@Override
	public boolean canContinueToUse() {
		return this.active();
	}

	@Override
	public void start() {
		this.wolf.setAggressive(true);
		this.pathCooldown = 0;
		this.meleeCooldown = 0;
		this.onStart();
	}

	@Override
	public void stop() {
		this.onStop();
		this.wolf.setAggressive(false);
		this.wolf.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = this.wolf.getTarget();
		MangudaiKind kind = WolfStorage.of(this.wolf).mangudai.kind;
		if (target == null || kind == MangudaiKind.NONE) {
			return;
		}
		this.pathCooldown = Math.max(this.pathCooldown - 1, 0);
		this.meleeCooldown = Math.max(this.meleeCooldown - 1, 0);
		this.fight(target);
	}

	protected double flatDistance(LivingEntity target) {
		double dx = target.getX() - this.wolf.getX();
		double dz = target.getZ() - this.wolf.getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}
}
