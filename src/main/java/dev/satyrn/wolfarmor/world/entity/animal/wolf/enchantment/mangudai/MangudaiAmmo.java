// The ammo of a Mangudai rider. The rider takes it from the off hand of the wolf, then from the plain chest. The rules
// follow ProjectileWeaponItem. Infinity gives no cost but the wolf still needs 1 arrow. Multishot fires 3 projectiles
// for 1 arrow. A player cannot pick up the extra projectiles and the free ones (the intangible component makes the
// arrow CREATIVE_ONLY).
package dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class MangudaiAmmo {
	private MangudaiAmmo() {
	}

	/** Where a stack of ammo lies. A shot takes it from the off hand or from a slot of the plain chest. */
	public record Location(boolean offhand, int slot) {
	}

	/**
	 * The location of the first stack that the weapon can fire, or null. The off hand comes first. Then the first fitting
	 * stack of the plain chest comes. A copper or an ender chest is never a source, because carried() is empty for
	 * them. A trident needs no ammo and gives null.
	 */
	public static Location find(Wolf wolf, WolfData data, ItemStack weapon) {
		if (!(weapon.getItem() instanceof ProjectileWeaponItem launcher)) {
			return null;
		}
		Predicate<ItemStack> accepts = launcher.getSupportedHeldProjectiles();
		return locate(wolf.getOffhandItem(), data.carried().getItems(), stack -> !stack.isEmpty() && accepts.test(stack));
	}

	/** The ammo order on any stack type. The off hand wins if it fits. Else the first fitting chest slot wins. */
	static <T> Location locate(T offhand, List<T> chest, Predicate<T> usable) {
		if (usable.test(offhand)) {
			return new Location(true, 0);
		}
		for (int i = 0; i < chest.size(); i++) {
			if (usable.test(chest.get(i))) {
				return new Location(false, i);
			}
		}
		return null;
	}

	/**
	 * Takes the ammo of 1 volley from the location. The list holds one stack for each projectile. A player cannot pick
	 * up a stack with the intangible component. The list is empty if the weapon cannot use the stack.
	 */
	public static List<ItemStack> draw(ServerLevel level, Wolf wolf, ItemStack weapon, WolfData data, Location where) {
		ItemStack ammo = where.offhand() ? wolf.getOffhandItem() : data.carried().getItem(where.slot());
		if (ammo.isEmpty()) {
			return List.of();
		}
		int count = EnchantmentHelper.processProjectileCount(level, weapon, wolf, 1);
		List<ItemStack> drawn = new ArrayList<>(count);
		ItemStack copy = ammo.copy();
		for (int i = 0; i < count; i++) {
			ItemStack one = use(level, weapon, i == 0 ? ammo : copy, i > 0);
			if (!one.isEmpty()) {
				drawn.add(one);
			}
		}
		if (where.offhand()) {
			// The rider must check its ammo again, as it does after a change of the chest.
			data.mangudai.dirty = true;
		} else {
			data.carried().setChanged();
		}
		return drawn;
	}

	/** One projectile. Infinity or a forced free shot gives a copy that a player cannot pick up. */
	private static ItemStack use(ServerLevel level, ItemStack weapon, ItemStack projectile, boolean free) {
		int cost = free ? 0 : EnchantmentHelper.processAmmoUse(level, weapon, projectile, 1);
		if (cost > projectile.getCount()) {
			return ItemStack.EMPTY;
		}
		if (cost == 0) {
			ItemStack copy = projectile.copyWithCount(1);
			copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
			return copy;
		}
		return projectile.split(cost);
	}
}
