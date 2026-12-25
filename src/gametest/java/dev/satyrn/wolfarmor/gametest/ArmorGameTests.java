// Game tests of wolf armor in the body slot.
package dev.satyrn.wolfarmor.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorGameTests {
	/** Wolf armor in the body slot stays there and the wolf reports it. */
	@SuppressWarnings("removal")
	@GameTest
	public void armorEquip(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		TestKit.giveArmor(wolf, new ItemStack(Items.WOLF_ARMOR));
		helper.assertTrue(wolf.isWearingBodyArmor(), Component.literal("The wolf does not wear armor."));
		helper.assertTrue(wolf.getBodyArmorItem().is(Items.WOLF_ARMOR), Component.literal("Wrong armor item."));
		helper.succeed();
	}
}
