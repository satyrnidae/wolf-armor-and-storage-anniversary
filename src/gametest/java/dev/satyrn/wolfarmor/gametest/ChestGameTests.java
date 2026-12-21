// Game tests of the wolf chest. They cover attach, save and load, and drop.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ChestGameTests {
	/** A chest item in the main hand of the owner attaches a chest. */
	@GameTest
	public void chestAttach(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = WolfTestKit.tamedWolf(helper, owner);
		InteractionResult result = WolfTestKit.interact(owner, wolf, new ItemStack(Items.CHEST));
		helper.assertTrue(result.consumesAction(), Component.literal("The use did not run."));
		helper.assertTrue(WolfHooks.of(wolf).hasChest(), Component.literal("The wolf has no chest."));
		helper.succeed();
	}

	/** A chest with an item saves with the wolf and loads in a new wolf. */
	@GameTest
	public void chestPersist(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = WolfTestKit.tamedWolf(helper, owner);
		WolfTestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.DIAMOND, 3));
		var data = WolfHooks.of(WolfTestKit.saveAndLoad(helper, wolf));
		helper.assertTrue(data.hasChest(), Component.literal("The copy has no chest."));
		helper.assertTrue(data.inventory().getItem(0).is(Items.DIAMOND), Component.literal("The copy lost the item."));
		helper.assertTrue(data.inventory().getItem(0).getCount() == 3, Component.literal("The copy lost the count."));
		helper.succeed();
	}

	/** The chest contents of a wolf drop as item entities. */
	@GameTest
	public void chestDrop(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = WolfTestKit.tamedWolf(helper, owner);
		WolfTestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.DIAMOND, 2));
		WolfHooks.of(wolf).dropAll(helper.getLevel());
		helper.assertTrue(WolfHooks.of(wolf).inventory().isEmpty(), Component.literal("The chest is not empty."));
		var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, wolf.getBoundingBox().inflate(3.0));
		helper.assertTrue(!drops.isEmpty(), Component.literal("No item dropped."));
		helper.succeed();
	}
}
