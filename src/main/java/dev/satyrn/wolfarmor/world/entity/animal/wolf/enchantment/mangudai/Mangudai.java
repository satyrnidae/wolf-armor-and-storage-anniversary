// The Mangudai rider of a wolf. A bow, a crossbow, a spear or a trident with the enchantment in the main hand gives the
// wolf a small skeleton on its back. The rider is not an entity. It is state of the wolf, and it shoots at the target
// of the wolf from its own eyes. The rules require a source item in the main hand, an adult standing wolf with a
// target, no shield, no real passenger and ammo. A change from yes to no sends the rider away with soul particles. The
// fire speeds are in MangudaiTiming.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.DisplaySync;
import dev.satyrn.wolfarmor.network.MangudaiSync;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class Mangudai {
	public static final ResourceKey<Enchantment> KEY =
		ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("wolfarmor", "mangudai"));

	/** The speed of every shot of a mob. */
	private static final float SPEED = 1.6F;
	/** The check of the source and the ammo runs each 20 ticks, and at once when the chest changes. */
	private static final int CHECK_TICKS = 20;
	/** The rider stays about this many ticks after the target clears, in case the wolf picks a new target. */
	private static final int GRACE_TICKS = 100;
	/** The wait changes by up to this many ticks, up or down, each time. */
	private static final int GRACE_SPREAD = 20;
	/** The rider waits this long after it appears before its first draw. */
	private static final int APPEAR_TICKS = 10;
	/** A protected entity is hit if the line of a shot passes within this many blocks of its box. */
	private static final double ALLY_MARGIN = 0.3D;

	private Mangudai() {
	}

	/** The main hand item that gives the rider a weapon. */
	public record Source(ItemStack stack, MangudaiKind kind) {
	}

	private static Holder<Enchantment> holder(Level level) {
		return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(KEY).orElse(null);
	}

	/** True if the stack has the Mangudai enchantment. The client uses it too, for the render rules. */
	public static boolean enchanted(Level level, ItemStack stack) {
		Holder<Enchantment> holder = holder(level);
		return holder != null && !stack.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel(holder, stack) > 0;
	}

	/**
	 * The kind of the rider that a main hand item gives. NONE if the item has no enchantment, is no weapon of the
	 * kinds, or if a meal holds it in the stash, because then the weapon is not in the hand.
	 */
	static MangudaiKind sourceKind(MangudaiKind kind, boolean enchanted, boolean swapped) {
		return enchanted && !swapped ? kind : MangudaiKind.NONE;
	}

	/** The main hand item if it gives a rider, else null. The chest is never searched. */
	public static Source find(Wolf wolf, WolfData data, ServerLevel level) {
		ItemStack stack = wolf.getMainHandItem();
		MangudaiKind kind = sourceKind(MangudaiKind.of(stack), enchanted(level, stack), data.swapped);
		return kind == MangudaiKind.NONE ? null : new Source(stack, kind);
	}

	/** The real stack that the rider holds, or empty if there is no rider. The display code reads it. */
	public static ItemStack held(Wolf wolf, WolfData data) {
		return data.mangudai.present() ? wolf.getMainHandItem() : ItemStack.EMPTY;
	}

	/** The stack of the current source, or empty if it is gone or no longer qualifies. */
	private static ItemStack current(Wolf wolf, WolfData data, ServerLevel level) {
		ItemStack stack = wolf.getMainHandItem();
		return sourceKind(MangudaiKind.of(stack), enchanted(level, stack), data.swapped) == data.mangudai.kind
			? stack : ItemStack.EMPTY;
	}

	/** True if the weapon has what it needs to fire. A trident needs nothing. */
	private static boolean hasAmmo(Wolf wolf, WolfData data, MangudaiKind kind, ItemStack weapon) {
		return kind == MangudaiKind.TRIDENT || kind == MangudaiKind.SPEAR || MangudaiAmmo.find(wolf, data, weapon) != null;
	}

	/** The rules of presence that need no search. */
	private static boolean allowed(Wolf wolf) {
		return WolfConfig.mangudai && wolf.isAlive() && !wolf.isBaby() && !wolf.isInSittingPose() && !wolf.isVehicle()
			&& Gear.shieldSlot(wolf) == null;
	}

	/** Runs once each tick on a server for a wolf. */
	public static void tick(Wolf wolf, ServerLevel level, WolfData data) {
		MangudaiState state = data.mangudai;
		LivingEntity target = wolf.getTarget();
		boolean hasTarget = target != null && target.isAlive();
		if (!allowed(wolf) || data.swapped) {
			state.idleTicks = 0;
			if (state.present()) {
				dismiss(wolf, level, data);
			}
			state.checkTimer = 0;
			return;
		}
		if (!hasTarget) {
			// The rider stays for a while, in case the wolf picks a new target.
			if (state.present() && state.idleTicks == 0) {
				state.graceTicks = GRACE_TICKS + wolf.getRandom().nextInt(2 * GRACE_SPREAD + 1) - GRACE_SPREAD;
			}
			if (state.present() && ++state.idleTicks <= state.graceTicks) {
				MangudaiSync.tick(wolf, data);
				return;
			}
			state.idleTicks = 0;
			if (state.present()) {
				dismiss(wolf, level, data);
			}
			state.checkTimer = 0;
			return;
		}
		state.idleTicks = 0;
		if (state.present()) {
			if (state.dirty || --state.checkTimer <= 0) {
				state.dirty = false;
				state.checkTimer = CHECK_TICKS;
				ItemStack weapon = current(wolf, data, level);
				if (weapon.isEmpty() || !hasAmmo(wolf, data, state.kind, weapon)) {
					dismiss(wolf, level, data);
					return;
				}
			}
		} else {
			if (!state.dirty && --state.checkTimer > 0) {
				return;
			}
			state.dirty = false;
			state.checkTimer = CHECK_TICKS;
			Source source = find(wolf, data, level);
			if (source == null || !hasAmmo(wolf, data, source.kind(), source.stack())) {
				return;
			}
			state.reset();
			state.dirty = false;
			state.checkTimer = CHECK_TICKS;
			state.kind = source.kind();
			state.beginPhase(MangudaiState.Phase.WAIT, level.getGameTime(), APPEAR_TICKS);
			level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.SOUL_ESCAPE.value(),
				wolf.getSoundSource(), 0.6F, 1.0F);
			puff(wolf, level, data.mangudai.kind, ParticleTypes.SOUL, 8);
			// The back item goes away now, not at the next check, because the rider holds it.
			DisplaySync.refresh(wolf);
		}
		look(wolf, state, target);
		step(wolf, level, data, target);
		MangudaiSync.tick(wolf, data);
	}

	/**
	 * The look vector of the rider. It starts at the muzzle, the eyes of the rider, and not at the eyes of the wolf. It
	 * ends at the point of the target that the shots aim at, and it has the same lift as the shots.
	 */
	private static void look(Wolf wolf, MangudaiState state, LivingEntity target) {
		if (state.kind == MangudaiKind.SPEAR && state.phase == MangudaiState.Phase.DRAW) {
			// A charging spear rider looks to the front with the wolf and does not turn to the target.
			state.lookYaw = wolf.yBodyRot;
			state.lookPitch = 0.0F;
			return;
		}
		Vec3 origin = ItemPlacement.riderEye(wolf.position(), wolf.yBodyRot, state.kind)
			.subtract(0.0D, 0.1D, 0.0D);
		double dx = target.getX() - origin.x;
		double dz = target.getZ() - origin.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		double dy = aimDy(flat, target.getY(0.3333333333333333D) - origin.y);
		state.lookYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
		state.lookPitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
	}

	/** The rider goes away with soul particles, as it came. */
	public static void dismiss(Wolf wolf, ServerLevel level, WolfData data) {
		puff(wolf, level, data.mangudai.kind, ParticleTypes.SOUL, 8);
		data.mangudai.reset();
		data.mangudai.dirty = true;
		MangudaiSync.tick(wolf, data);
		// The weapon lies on the back again at once.
		DisplaySync.refresh(wolf);
	}

	private static void puff(Wolf wolf, ServerLevel level, MangudaiKind kind,
		net.minecraft.core.particles.SimpleParticleType type, int count) {
		Vec3 eye = ItemPlacement.riderEye(wolf.position(), wolf.yBodyRot, kind);
		level.sendParticles(type, eye.x, eye.y - 0.4D, eye.z, count, 0.15D, 0.2D, 0.15D, 0.01D);
	}

	/** Moves the cycle forward and fires when a phase ends. */
	private static void step(Wolf wolf, ServerLevel level, WolfData data, LivingEntity target) {
		MangudaiState state = data.mangudai;
		long now = level.getGameTime();
		if (now < state.phaseStart + state.phaseLength) {
			return;
		}
		// The spear rider does not shoot. The goal of the wolf runs the charge and calls stab.
		if (state.kind == MangudaiKind.SPEAR) {
			return;
		}
		ItemStack weapon = current(wolf, data, level);
		if (weapon.isEmpty()) {
			return;
		}
		MangudaiKind kind = state.kind;
		switch (state.phase) {
			case WAIT -> beginDraw(wolf, level, state, weapon);
			case DRAW -> {
				if (kind == MangudaiKind.CROSSBOW) {
					level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(),
						wolf.getSoundSource(), 1.0F, 1.0F);
					state.beginPhase(MangudaiState.Phase.HOLD, now, MangudaiTiming.hold(kind, wolf.getRandom().nextInt(
						MangudaiTiming.CROSSBOW_HOLD_RANDOM)));
				} else {
					attempt(wolf, level, data, target, weapon);
				}
			}
			case HOLD -> attempt(wolf, level, data, target, weapon);
		}
	}

	private static void beginDraw(Wolf wolf, ServerLevel level, MangudaiState state, ItemStack weapon) {
		int length = MangudaiTiming.draw(state.kind, state.kind == MangudaiKind.CROSSBOW
			? CrossbowItem.getChargeDuration(weapon, wolf) : 0);
		if (state.kind == MangudaiKind.CROSSBOW) {
			level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.CROSSBOW_LOADING_START.value(),
				wolf.getSoundSource(), 0.5F, 1.0F);
		}
		state.beginPhase(MangudaiState.Phase.DRAW, level.getGameTime(), length);
	}

	/** Fires if the target is in range and the line is clear. Else the rider holds the shot and tries again next tick. */
	private static void attempt(Wolf wolf, ServerLevel level, WolfData data, LivingEntity target, ItemStack weapon) {
		MangudaiState state = data.mangudai;
		MangudaiKind kind = state.kind;
		Vec3 eye = ItemPlacement.riderEye(wolf.position(), wolf.yBodyRot, kind);
		double dx = target.getX() - eye.x;
		double dz = target.getZ() - eye.z;
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance > MangudaiTiming.range(kind) || !lineClear(wolf, level, eye, target, weapon)) {
			return;
		}
		Vec3 origin = eye.subtract(0.0D, 0.1D, 0.0D);
		boolean fired = switch (kind) {
			case BOW -> shootBow(wolf, level, data, weapon, target, origin, distance);
			case CROSSBOW -> shootCrossbow(wolf, level, data, weapon, target, origin);
			case TRIDENT -> shootTrident(wolf, level, weapon, target, origin);
			case SPEAR, NONE -> false;
		};
		if (!fired) {
			dismiss(wolf, level, data);
			return;
		}
		state.shots++;
		boolean[] broke = {false};
		weapon.hurtAndBreak(1, level, null, item -> broke[0] = true);
		if (broke[0]) {
			level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.ITEM_BREAK.value(),
				wolf.getSoundSource(), 0.8F, 0.8F + wolf.getRandom().nextFloat() * 0.4F);
			dismiss(wolf, level, data);
			return;
		}
		long now = level.getGameTime();
		if (kind == MangudaiKind.CROSSBOW) {
			beginDraw(wolf, level, state, weapon);
		} else {
			state.beginPhase(MangudaiState.Phase.WAIT, now, MangudaiTiming.wait(kind, distance));
		}
	}

	/**
	 * A thrust of the spear rider at a target in reach. The hit is the damage of the wolf plus the kinetic boost of the
	 * spear. The boost uses the speed of the wolf along its look against the speed of the target, as for a mob with a
	 * spear. The spear needs the speed of its kinetic condition, so a wolf that walks does not hit. Returns true if it
	 * hit. The spear wears and the rider goes away if it breaks.
	 */
	public static boolean stab(Wolf wolf, ServerLevel level, WolfData data, LivingEntity target) {
		ItemStack weapon = current(wolf, data, level);
		if (weapon.isEmpty() || data.mangudai.kind != MangudaiKind.SPEAR) {
			return false;
		}
		AttackRange range = weapon.get(DataComponents.ATTACK_RANGE);
		boolean inReach = wolf.isWithinMeleeAttackRange(target)
			|| (range != null && range.isInRange(wolf, target.getBoundingBox(), 0.0D));
		if (!inReach || !wolf.getSensing().hasLineOfSight(target)) {
			return false;
		}
		KineticWeapon kinetic = weapon.get(DataComponents.KINETIC_WEAPON);
		Vec3 look = wolf.getLookAngle();
		double speed = look.dot(KineticWeapon.getMotion(wolf));
		double relative = Math.max(0.0D, speed - look.dot(KineticWeapon.getMotion(target)));
		float damage = (float) wolf.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
		if (kinetic != null) {
			// A mob has 0.2 of the action factor of a player in the conditions.
			if (kinetic.damageConditions().isPresent() && !kinetic.damageConditions().get().test(0, speed, relative, 0.2D)) {
				return false;
			}
			damage += Mth.floor(relative * kinetic.damageMultiplier());
		}
		if (!target.hurtServer(level, wolf.damageSources().mobAttack(wolf), damage)) {
			return false;
		}
		if (kinetic != null) {
			kinetic.makeSound(wolf);
		}
		data.mangudai.shots++;
		boolean[] broke = {false};
		weapon.hurtAndBreak(1, level, null, item -> broke[0] = true);
		if (broke[0]) {
			level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.ITEM_BREAK.value(),
				wolf.getSoundSource(), 0.8F, 0.8F + wolf.getRandom().nextFloat() * 0.4F);
			dismiss(wolf, level, data);
		}
		return true;
	}

	/**
	 * True if no block is on the line from the eye to the target, and no protected entity is on the line or on the
	 * outer lines of a multishot fan. A protected entity is a living entity that is not hostile, or an ally of the wolf.
	 */
	static boolean lineClear(Wolf wolf, ServerLevel level, Vec3 eye, LivingEntity target, ItemStack weapon) {
		Vec3 aim = new Vec3(target.getX(), target.getY(0.3333333333333333D), target.getZ());
		HitResult block = level.clip(new ClipContext(eye, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wolf));
		if (block.getType() != HitResult.Type.MISS) {
			return false;
		}
		if (protectedOnLine(wolf, level, eye, aim, target)) {
			return false;
		}
		if (MangudaiKind.of(weapon) == MangudaiKind.CROSSBOW) {
			float maxAngle = EnchantmentHelper.processProjectileSpread(level, weapon, wolf, 0.0F);
			if (maxAngle > 0.0F) {
				double length = aim.subtract(eye).length();
				for (float angle : new float[] {-maxAngle, -maxAngle / 2.0F, maxAngle / 2.0F, maxAngle}) {
					Vector3f shot = shotVector(wolf, target, eye, angle);
					Vec3 end = eye.add(shot.x() * length, shot.y() * length, shot.z() * length);
					if (protectedOnLine(wolf, level, eye, end, target)) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** True if a protected entity other than the target is on the line from the start to the end. */
	private static boolean protectedOnLine(Wolf wolf, ServerLevel level, Vec3 start, Vec3 end, LivingEntity target) {
		LivingEntity owner = wolf.getOwner();
		AABB area = new AABB(start, end).inflate(1.0D);
		List<Entity> near = level.getEntities(wolf, area, entity -> entity != target && entity instanceof LivingEntity);
		for (Entity entity : near) {
			boolean safe = entity == owner || entity.isAlliedTo(wolf) || !(entity instanceof Enemy)
				|| (entity instanceof OwnableEntity pet && owner != null && pet.getOwner() == owner);
			if (safe && entity.getBoundingBox().inflate(ALLY_MARGIN).clip(start, end).isPresent()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The height of the shot vector for a target dy higher than the muzzle at a flat distance. The vanilla mobs add 0.2 of
	 * the distance. That is more than the drop of an arrow, so a rider that fires from low on a wolf shoots over a big
	 * foe. This steps the flight of the arrow (speed 1.6, drag 0.99, gravity 0.05) and corrects the height until it hits
	 * the point.
	 */
	static double aimDy(double flat, double dy) {
		if (flat < 1.0E-3D) {
			return dy;
		}
		double aim = dy;
		for (int pass = 0; pass < 6; pass++) {
			double length = Math.sqrt(flat * flat + aim * aim);
			double vx = SPEED * flat / length;
			double vy = SPEED * aim / length;
			double x = 0.0D;
			double y = 0.0D;
			double hit = Double.NaN;
			for (int tick = 0; tick < 120; tick++) {
				double nextX = x + vx;
				double nextY = y + vy;
				if (nextX >= flat) {
					hit = y + (nextY - y) * (flat - x) / (nextX - x);
					break;
				}
				x = nextX;
				y = nextY;
				vx *= 0.99D;
				vy = vy * 0.99D - 0.05D;
			}
			if (Double.isNaN(hit)) {
				break;
			}
			aim += dy - hit;
		}
		return aim;
	}

	private static float uncertainty(ServerLevel level) {
		return 14 - level.getDifficulty().getId() * 4;
	}

	private static void sound(Wolf wolf, ServerLevel level, SoundEvent sound) {
		level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), sound, wolf.getSoundSource(), 1.0F,
			1.0F / (wolf.getRandom().nextFloat() * 0.4F + 0.8F));
	}

	private static boolean shootBow(Wolf wolf, ServerLevel level, WolfData data, ItemStack weapon, LivingEntity target,
		Vec3 origin, double distance) {
		MangudaiAmmo.Location where = MangudaiAmmo.find(wolf, data, weapon);
		if (where == null) {
			return false;
		}
		List<ItemStack> drawn = MangudaiAmmo.draw(level, wolf, weapon, data, where);
		if (drawn.isEmpty()) {
			return false;
		}
		float power = MangudaiTiming.power(MangudaiKind.BOW, distance);
		for (ItemStack projectile : drawn) {
			AbstractArrow arrow = ProjectileUtil.getMobArrow(wolf, projectile, power, weapon);
			arrow.setPos(origin);
			double dx = target.getX() - origin.x;
			double dy = target.getY(0.3333333333333333D) - origin.y;
			double dz = target.getZ() - origin.z;
			double flat = Math.sqrt(dx * dx + dz * dz);
			Projectile.spawnProjectileUsingShoot(arrow, level, projectile, dx, aimDy(flat, dy), dz, SPEED, uncertainty(level));
		}
		sound(wolf, level, SoundEvents.SKELETON_SHOOT);
		return true;
	}

	private static boolean shootCrossbow(Wolf wolf, ServerLevel level, WolfData data, ItemStack weapon,
		LivingEntity target, Vec3 origin) {
		MangudaiAmmo.Location where = MangudaiAmmo.find(wolf, data, weapon);
		if (where == null) {
			return false;
		}
		List<ItemStack> drawn = MangudaiAmmo.draw(level, wolf, weapon, data, where);
		if (drawn.isEmpty()) {
			return false;
		}
		float maxAngle = EnchantmentHelper.processProjectileSpread(level, weapon, wolf, 0.0F);
		float step = drawn.size() == 1 ? 0.0F : 2.0F * maxAngle / (drawn.size() - 1);
		float offset = (drawn.size() - 1) % 2 * step / 2.0F;
		float direction = 1.0F;
		for (int i = 0; i < drawn.size(); i++) {
			ItemStack projectile = drawn.get(i);
			float angle = offset + direction * ((i + 1) / 2) * step;
			direction = -direction;
			Projectile entity;
			if (projectile.is(Items.FIREWORK_ROCKET)) {
				entity = new FireworkRocketEntity(level, projectile, origin.x, origin.y, origin.z, true);
				entity.setOwner(wolf);
			} else {
				ArrowItem item = projectile.getItem() instanceof ArrowItem arrow ? arrow : (ArrowItem) Items.ARROW;
				AbstractArrow arrow = item.createArrow(level, projectile, wolf, weapon);
				arrow.setPos(origin);
				arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
				entity = arrow;
			}
			Vector3f shot = shotVector(wolf, target, origin, angle);
			Projectile.spawnProjectile(entity, level, projectile,
				p -> p.shoot(shot.x(), shot.y(), shot.z(), SPEED, uncertainty(level)));
			float pitch = i == 0 ? 1.0F : (1.0F / (wolf.getRandom().nextFloat() * 0.5F + 1.8F) + ((i & 1) == 1 ? 0.63F : 0.43F));
			level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.CROSSBOW_SHOOT, wolf.getSoundSource(),
				1.0F, pitch);
		}
		return true;
	}

	/** The direction of a crossbow shot, turned by the spread angle. This is the vector of CrossbowItem for a mob. */
	private static Vector3f shotVector(Wolf wolf, LivingEntity target, Vec3 origin, float angle) {
		double dx = target.getX() - origin.x;
		double dz = target.getZ() - origin.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		double dy = aimDy(flat, target.getY(0.3333333333333333D) - origin.y);
		Vector3f view = new Vector3f((float) dx, (float) dy, (float) dz).normalize();
		Vector3f right = new Vector3f(view).cross(new Vector3f(0.0F, 1.0F, 0.0F));
		if (right.lengthSquared() <= 1.0E-7F) {
			Vec3 up = wolf.getUpVector(1.0F);
			right = new Vector3f(view).cross(up.toVector3f());
		}
		Vector3f axis = new Vector3f(view).rotateAxis(1.5707964F, right.x, right.y, right.z);
		return new Vector3f(view).rotateAxis(angle * 0.017453292F, axis.x, axis.y, axis.z);
	}

	private static boolean shootTrident(Wolf wolf, ServerLevel level, ItemStack weapon, LivingEntity target, Vec3 origin) {
		// The thrown trident is a copy. A player cannot pick it up, so the source never leaves the wolf.
		ItemStack copy = weapon.copyWithCount(1);
		ThrownTrident trident = new ThrownTrident(level, wolf, copy);
		trident.setPos(origin);
		double dx = target.getX() - origin.x;
		double dy = target.getY(0.3333333333333333D) - origin.y;
		double dz = target.getZ() - origin.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		Projectile.spawnProjectileUsingShoot(trident, level, copy, dx, aimDy(flat, dy), dz, SPEED, uncertainty(level));
		sound(wolf, level, SoundEvents.DROWNED_SHOOT);
		return true;
	}
}
