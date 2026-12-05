// What a player does to a wolf. A player may attach or remove the chest or open the inventory. Only the owner may do
// any of it, and a pup refuses all of it. The first matching action wins, in this order. A chest item attaches. Any use
// while sneaking opens the inventory. The wolf menu removes the chest. Food is the exception. The player feeds the food
// of the wolf, and other food gets the vanilla handling.
package dev.satyrn.wolfarmor.world.entity.animal.wolf;

import dev.satyrn.wolfarmor.advancements.WolfAdvancements;
import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.inventory.WolfChest;
import dev.satyrn.wolfarmor.world.inventory.WolfEnderMenu;
import dev.satyrn.wolfarmor.world.inventory.WolfEnderView;
import dev.satyrn.wolfarmor.world.inventory.WolfMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class WolfActions {
	/** Items that attach a chest. The datapack of the mod defines the tag. */
	public static final TagKey<Item> WOLF_CHESTS =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "wolf_chests"));

	/** Items that fit the body armor slot of the wolf menu. The datapack of the mod defines the tag. */
	public static final TagKey<Item> WOLF_ARMOR =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "wolf_armor"));

	/** Items that fit the main hand slot of the wolf menu. The datapack of the mod defines the tag. */
	public static final TagKey<Item> VALID_MAIN_HAND_ITEMS =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "valid_main_hand_items"));

	/** Items that the wolf holds by the handle in its mouth, like an axe. The datapack of the mod defines the tag. */
	public static final TagKey<Item> HANDLE_HELD_ITEMS =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "handle_held_items"));

	/** Items in the chest that hang from the side of the wolf. The datapack of the mod defines the tag. */
	public static final TagKey<Item> CHEST_SIDE_MOUNT_ITEMS =
		TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wolfarmor", "chest_side_mount_items"));

	private WolfActions() {
	}

	/** True if the item attaches a chest. An ender chest needs the server option. */
	public static boolean isChestItem(ItemStack stack) {
		return stack.is(WOLF_CHESTS) && (WolfConfig.enderChests || !stack.is(Items.ENDER_CHEST));
	}

	/** True if the wolf is an adult wolf of this player. The code refuses tamed pups and wolves of others. */
	public static boolean mayUse(ServerPlayer player, Wolf wolf) {
		return wolf.isTame() && !wolf.isBaby() && wolf.isOwnedBy(player);
	}

	/**
	 * True if a use of the wolf opens the menu. The player must sneak. Food and armor that the wolf can wear go to
	 * vanilla. The client runs the vanilla equip as a prediction, so a menu here would leave the client with armor that
	 * the server never equipped.
	 */
	public static boolean opensMenu(boolean sneaking, boolean food, boolean equippableArmor) {
		return sneaking && !food && !equippableArmor;
	}

	/** Runs the action for a use of the main hand on a wolf. PASS means the game continues as in vanilla. */
	public static InteractionResult use(ServerPlayer player, Wolf wolf) {
		if (feed(player, wolf)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		if (!mayUse(player, wolf)) {
			return InteractionResult.PASS;
		}
		WolfData data = WolfStorage.of(wolf);
		ItemStack held = player.getMainHandItem();
		boolean sneaking = player.isSecondaryUseActive();
		if (sneaking) {
			// The chest actions must see the real main hand item, not the food of a meal.
			WolfAutoEat.cancel(wolf);
		}

		if (!data.chest && isChestItem(held)) {
			attachChest(player, wolf, data, held);
		} else if (opensMenu(sneaking, wolf.isFood(held),
			wolf.isEquippableInSlot(held, EquipmentSlot.BODY) && !wolf.isWearingBodyArmor())) {
			WolfChest.open(player, wolf);
		} else {
			return InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	/**
	 * Food in the hand of any player fills the hunger of a tamed wolf that needs food or health. The saturation then
	 * heals the wolf, and this replaces the vanilla heal. With hunger off, the vanilla heal from eating applies.
	 * A wolf that needs nothing gets the vanilla handling, so breeding food still works.
	 */
	private static boolean feed(ServerPlayer player, Wolf wolf) {
		ItemStack held = player.getMainHandItem();
		FoodProperties food = held.get(DataComponents.FOOD);
		if (!WolfConfig.hunger || !wolf.isTame() || food == null || !wolf.isFood(held)) {
			return false;
		}
		if (!WolfStorage.of(wolf).hunger.needFood() && !food.canAlwaysEat()) {
			// A full wolf refuses food, as a player does. A hurt wolf must not get the vanilla heal from it, so the
			// breed handling of Animal runs here. An unhurt wolf gets the vanilla handling.
			return wolf.getHealth() < wolf.getMaxHealth() && breed(player, wolf, held);
		}
		WolfStorage.of(wolf).hunger.addStats(food.nutrition(), food.saturation());
		// The effects apply before the stack shrinks, because an effect may read the stack.
		WolfAutoEat.applyConsumeEffects(wolf, player.level(), held);
		if (!player.isCreative()) {
			held.shrink(1);
		}
		wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F, 1.0F);
		return true;
	}

	/**
	 * The breed handling of Animal.mobInteract, without the vanilla heal that comes before it for a hurt wolf. An adult in
	 * love mode or a pup that grows consumes the food. Otherwise the code refuses the food and keeps it. Always true,
	 * because this code handles the use of the food.
	 */
	private static boolean breed(ServerPlayer player, Wolf wolf, ItemStack held) {
		int age = wolf.getAge();
		if (age == 0 && wolf.canFallInLove()) {
			if (!player.isCreative()) {
				held.shrink(1);
			}
			wolf.setInLove(player);
			wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F, 1.0F);
		} else if (wolf.isBaby()) {
			if (!player.isCreative()) {
				held.shrink(1);
			}
			wolf.ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-age), true);
			wolf.playSound(SoundEvents.GENERIC_EAT.value(), 0.5F, 1.0F);
		}
		return true;
	}

	private static void attachChest(ServerPlayer player, Wolf wolf, WolfData data, ItemStack held) {
		data.chest = true;
		data.chestItem = held.copyWithCount(1);
		WolfAdvancements.onChest(wolf);
		if (!player.isCreative()) {
			held.shrink(1);
		}
		wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	/**
	 * The remove chest button of the wolf screen. The player must have the menu of this wolf open and own the wolf, and
	 * the wolf must have a chest. The menu closes after the code removes the chest.
	 */
	public static void removeChestFromMenu(ServerPlayer player, int wolfId) {
		if (!(player.level().getEntity(wolfId) instanceof Wolf wolf)) {
			return;
		}
		WolfData data = WolfStorage.of(wolf);
		boolean ownMenu = player.containerMenu instanceof WolfMenu menu && menu.chestContainer() == data.inventory
			|| player.containerMenu instanceof WolfEnderMenu ender
				&& ender.enderContainer() instanceof WolfEnderView view && view.viewsWolf(data.inventory);
		if (!ownMenu || !data.chest || !mayUse(player, wolf)) {
			return;
		}
		removeChest(player, wolf, data);
		player.closeContainer();
	}

	/** A chest item put in the chest slot of the plain menu. The item is already used up. */
	public static void attachChestFromMenu(ServerPlayer player, Wolf wolf, ItemStack item) {
		WolfData data = WolfStorage.of(wolf);
		if (!data.chest && mayUse(player, wolf) && isChestItem(item)) {
			data.chest = true;
			data.chestItem = item.copyWithCount(1);
			WolfAdvancements.onChest(wolf);
			wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
	}

	/** The chest slot of the plain menu. The menu closes after the code removes the chest. */
	public static void removeChestFromMenu(ServerPlayer player, Wolf wolf) {
		WolfData data = WolfStorage.of(wolf);
		if (data.chest && mayUse(player, wolf)) {
			removeChest(player, wolf, data);
			player.closeContainer();
		}
	}

	/** Drops the contents and one chest item. The prototype drops the contents only. */
	private static void removeChest(ServerPlayer player, Wolf wolf, WolfData data) {
		ServerLevel level = (ServerLevel) wolf.level();
		WolfStorage.dropAll(wolf, level);
		data.chest = false;
		wolf.spawnAtLocation(level, data.chestItem.isEmpty() ? new ItemStack(Items.CHEST) : data.chestItem);
		data.chestItem = ItemStack.EMPTY;
	}
}
