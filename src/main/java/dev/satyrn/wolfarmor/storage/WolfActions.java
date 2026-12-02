// What a player does to a wolf: attach or remove the chest, hand over or take the weapon, open the chest.
// Only the owner may do any of it, and a pup refuses all of it. The first matching action wins, in this order:
// chest item attaches, axe removes the chest, sword in hand gives the weapon while sneaking, an empty hand while
// sneaking opens the chest, or takes the weapon if the wolf has no chest.
package dev.satyrn.wolfarmor.storage;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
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

	private WolfActions() {
	}

	/** True if the wolf is an adult wolf of this player. Tamed pups and wolves of others are refused. */
	public static boolean mayUse(ServerPlayer player, Wolf wolf) {
		return wolf.isTame() && !wolf.isBaby() && wolf.isOwnedBy(player);
	}

	/** Runs the action for a use of the main hand on a wolf. PASS means the game continues as in vanilla. */
	public static InteractionResult use(ServerPlayer player, Wolf wolf) {
		if (!mayUse(player, wolf)) {
			return InteractionResult.PASS;
		}
		WolfData data = WolfStorage.of(wolf);
		ItemStack held = player.getMainHandItem();
		boolean sneaking = player.isSecondaryUseActive();

		if (!data.chest && held.is(WOLF_CHESTS)) {
			attachChest(player, wolf, data, held);
		} else if (data.chest && held.is(ItemTags.AXES)) {
			removeChest(player, wolf, data);
		} else if (sneaking && held.is(ItemTags.SWORDS) && wolf.getMainHandItem().isEmpty()) {
			giveWeapon(player, wolf, held);
		} else if (sneaking && held.isEmpty() && data.chest) {
			WolfChest.open(player, wolf);
		} else if (sneaking && held.isEmpty() && !wolf.getMainHandItem().isEmpty()) {
			takeWeapon(player, wolf);
		} else {
			return InteractionResult.PASS;
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	private static void attachChest(ServerPlayer player, Wolf wolf, WolfData data, ItemStack held) {
		data.chest = true;
		if (!player.isCreative()) {
			held.shrink(1);
		}
		wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	/** Drops the contents and one chest item. The prototype drops the contents only. */
	private static void removeChest(ServerPlayer player, Wolf wolf, WolfData data) {
		ServerLevel level = (ServerLevel) wolf.level();
		WolfStorage.dropAll(wolf, level);
		data.chest = false;
		wolf.spawnAtLocation(level, new ItemStack(Items.CHEST));
	}

	private static void giveWeapon(ServerPlayer player, Wolf wolf, ItemStack held) {
		wolf.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
		// A mob drops a held item 8.5% of the time by default. Make sure the sword is not lost with the wolf.
		wolf.setDropChance(EquipmentSlot.MAINHAND, 1.0F);
		if (!player.isCreative()) {
			held.setCount(0);
		}
		wolf.setOrderedToSit(true);
		wolf.setInSittingPose(true);
	}

	private static void takeWeapon(ServerPlayer player, Wolf wolf) {
		ItemStack weapon = wolf.getMainHandItem().copy();
		wolf.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, weapon);
	}
}
