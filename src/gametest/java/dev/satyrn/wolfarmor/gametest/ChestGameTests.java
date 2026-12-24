// Game tests of the wolf chest. They cover attach, save and load, drop and the copper chest menu.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.PlayerActions;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.GearContainer;
import dev.satyrn.wolfarmor.world.inventory.ChestOpener;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout;
import dev.satyrn.wolfarmor.world.inventory.WolfEnderMenu;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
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
	@SuppressWarnings("removal")
	@GameTest
	public void chestAttach(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		InteractionResult result = TestKit.interact(owner, wolf, new ItemStack(Items.CHEST));
		helper.assertTrue(result.consumesAction(), Component.literal("The use did not run."));
		helper.assertTrue(WolfHooks.of(wolf).hasChest(), Component.literal("The wolf has no chest."));
		helper.succeed();
	}

	/** A chest with an item saves with the wolf and loads in a new wolf. */
	@SuppressWarnings("removal")
	@GameTest
	public void chestPersist(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		TestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.DIAMOND, 3));
		var data = WolfHooks.of(TestKit.saveAndLoad(helper, wolf));
		helper.assertTrue(data.hasChest(), Component.literal("The copy has no chest."));
		helper.assertTrue(data.inventory().getItem(0).is(Items.DIAMOND), Component.literal("The copy lost the item."));
		helper.assertTrue(data.inventory().getItem(0).getCount() == 3, Component.literal("The copy lost the count."));
		helper.succeed();
	}

	/** The chest contents of a wolf drop as item entities. */
	@SuppressWarnings("removal")
	@GameTest
	public void chestDrop(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		TestKit.giveChest(wolf, new ItemStack(Items.CHEST), new ItemStack(Items.DIAMOND, 2));
		WolfHooks.of(wolf).dropAll(helper.getLevel());
		helper.assertTrue(WolfHooks.of(wolf).inventory().isEmpty(), Component.literal("The chest is not empty."));
		var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, wolf.getBoundingBox().inflate(3.0));
		helper.assertTrue(!drops.isEmpty(), Component.literal("No item dropped."));
		helper.succeed();
	}

	/** A wolf with a copper chest, 3 diamonds in the first slot and the owner next to it. */
	private static Wolf copperWolf(GameTestHelper helper, ServerPlayer owner) {
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		TestKit.giveChest(wolf, new ItemStack(Items.COPPER_CHEST.weathering().unaffected()),
			new ItemStack(Items.DIAMOND, 3));
		owner.setPos(wolf.getX(), wolf.getY(), wolf.getZ());
		return wolf;
	}

	/** The plain menu has the wolf storage in rows 3 to 5, and a moved item stays in the wolf after the close. */
	@SuppressWarnings("removal")
	@GameTest
	public void copperPlainMenu(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = copperWolf(helper, owner);
		ChestOpener.open(owner, wolf);
		AbstractContainerMenu menu = owner.containerMenu;
		helper.assertTrue(menu.getType() == MenuType.GENERIC_9x6, Component.literal("The menu is not generic_9x6."));
		helper.assertTrue(menu.getSlot(27).getItem().is(Items.DIAMOND), Component.literal("Slot 27 is not storage."));
		menu.clicked(27, 0, ContainerInput.PICKUP, owner);
		menu.clicked(40, 0, ContainerInput.PICKUP, owner);
		owner.closeContainer();
		ItemStack moved = WolfHooks.of(wolf).inventory().getItem(13);
		helper.assertTrue(moved.is(Items.DIAMOND) && moved.getCount() == 3,
			Component.literal("The item did not stay in the wolf."));
		helper.assertTrue(WolfHooks.of(wolf).inventory().getItem(0).isEmpty(), Component.literal("The item copied."));
		helper.succeed();
	}

	/** Only a plain click on the indicator slot takes the chest off. */
	@SuppressWarnings("removal")
	@GameTest
	public void copperIndicatorClicks(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = copperWolf(helper, owner);
		ChestOpener.open(owner, wolf);
		AbstractContainerMenu menu = owner.containerMenu;
		for (ContainerInput input : new ContainerInput[] {ContainerInput.QUICK_MOVE, ContainerInput.THROW,
			ContainerInput.SWAP, ContainerInput.CLONE, ContainerInput.PICKUP_ALL}) {
			menu.clicked(PlainLayout.INDICATOR_SLOT, 0, input, owner);
			helper.assertTrue(WolfHooks.of(wolf).hasChest(), Component.literal(input + " removed the chest."));
		}
		menu.clicked(PlainLayout.INDICATOR_SLOT, 0, ContainerInput.PICKUP, owner);
		helper.assertTrue(!WolfHooks.of(wolf).hasChest(), Component.literal("The click did not remove the chest."));
		helper.succeed();
	}

	/** The remove button of the large menu takes the copper chest off. */
	@SuppressWarnings("removal")
	@GameTest
	public void copperRemoveButton(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = copperWolf(helper, owner);
		owner.containerMenu = new WolfEnderMenu(MenuType.GENERIC_9x6, 1, owner.getInventory(),
			WolfHooks.of(wolf).inventory(), new GearContainer(wolf), new SimpleContainerData(3));
		PlayerActions.removeChestFromMenu(owner, wolf.getId());
		helper.assertTrue(!WolfHooks.of(wolf).hasChest(), Component.literal("The wolf still has the chest."));
		helper.succeed();
	}

	/** Only the owner can keep the menu of a copper chest wolf open. */
	@SuppressWarnings("removal")
	@GameTest
	public void copperOwnerRule(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = copperWolf(helper, owner);
		ServerPlayer other = helper.makeMockServerPlayerInLevel();
		other.setPos(wolf.getX(), wolf.getY(), wolf.getZ());
		ChestOpener.open(owner, wolf);
		helper.assertTrue(owner.containerMenu.stillValid(owner), Component.literal("The owner lost the menu."));
		helper.assertTrue(!owner.containerMenu.stillValid(other), Component.literal("Another player may use it."));
		owner.closeContainer();
		helper.succeed();
	}
}
