// Game tests of the ammo of a wolf. They cover the ammo order and the quiver state of the server.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiAmmo;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AmmoGameTests {
	/** A bow takes arrows from the off hand first, and a shot takes 1 arrow. */
	@SuppressWarnings("removal")
	@GameTest
	public void offhandAmmoComesFirst(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		wolf.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 5));
		TestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.ARROW, 7));
		WolfData data = WolfHooks.of(wolf);
		MangudaiAmmo.Location where = MangudaiAmmo.find(wolf, data, new ItemStack(Items.BOW));
		helper.assertTrue(where != null && where.offhand(), Component.literal("The off hand is not the first source."));
		helper.succeed();
	}

	/** A bow does not take an off hand rocket, so the plain chest gives the arrow. */
	@SuppressWarnings("removal")
	@GameTest
	public void bowIgnoresOffhandRocket(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		wolf.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.FIREWORK_ROCKET, 5));
		TestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.ARROW, 7));
		MangudaiAmmo.Location where = MangudaiAmmo.find(wolf, WolfHooks.of(wolf), new ItemStack(Items.BOW));
		helper.assertTrue(where != null && !where.offhand() && where.slot() == 0,
			Component.literal("The bow did not use the chest."));
		MangudaiAmmo.Location crossbow = MangudaiAmmo.find(wolf, WolfHooks.of(wolf), new ItemStack(Items.CROSSBOW));
		helper.assertTrue(crossbow != null && crossbow.offhand(), Component.literal("The crossbow ignored the rocket."));
		helper.succeed();
	}

	/** Arrows in an ender chest are no source for a bow and make no quiver. */
	@SuppressWarnings("removal")
	@GameTest
	public void enderChestIsNoSource(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		TestKit.giveChest(wolf, new ItemStack(Items.ENDER_CHEST), new ItemStack(Items.ARROW, 64));
		helper.assertTrue(MangudaiAmmo.find(wolf, WolfHooks.of(wolf), new ItemStack(Items.BOW)) == null,
			Component.literal("The ender chest gave ammo."));
		helper.assertTrue(DisplayItems.of(wolf).quiver() == DisplayItems.QUIVER_HIDDEN,
			Component.literal("The ender chest made a quiver."));
		helper.succeed();
	}

	/** The server counts the ammo of the off hand and the plain chest for the quiver. */
	@SuppressWarnings("removal")
	@GameTest
	public void quiverCountsOffhandAndChest(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		wolf.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 15));
		TestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.ARROW, 10));
		helper.assertTrue(DisplayItems.of(wolf).quiver() == DisplayItems.quiverState(25, 64, false, false, false),
			Component.literal("The quiver must count 25 arrows."));
		helper.succeed();
	}
}
