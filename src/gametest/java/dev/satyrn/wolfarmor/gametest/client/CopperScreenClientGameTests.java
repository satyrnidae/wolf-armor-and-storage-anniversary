// Client game test of the copper chest screen. It opens the screen at the gui scales 1 to 4 and takes a screenshot of
// each scale for a person to look at. The test compares no pixels.
package dev.satyrn.wolfarmor.gametest.client;

import dev.satyrn.wolfarmor.client.gui.screens.inventory.WolfEnderScreen;
import dev.satyrn.wolfarmor.gametest.TestKit;
import dev.satyrn.wolfarmor.world.inventory.ChestOpener;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CopperScreenClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("summon minecraft:wolf ~2 ~ ~");
			world.getConnection().waitForChunksRender();
			world.getConnection().waitForClientboundEntityUpdates(EntityTypes.WOLF);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Wolf wolf = player.level()
					.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(8.0)).getFirst();
				wolf.tame(player);
				TestKit.interact(player, wolf, new ItemStack(Items.COPPER_CHEST.weathering().unaffected()));
				ChestOpener.open(player, wolf);
			});
			context.waitForScreen(WolfEnderScreen.class);
			// A window of 854 by 480 pixels caps the gui scale at 2. This size allows scale 4.
			context.getInput().resizeWindow(1920, 1080);
			for (int scale = 1; scale <= 4; scale++) {
				int guiScale = scale;
				context.runOnClient(client -> {
					client.options.guiScale().set(guiScale);
					client.resizeGui();
				});
				context.waitTicks(5);
				context.takeScreenshot("copper_screen_scale_" + scale);
			}
		}
	}
}
