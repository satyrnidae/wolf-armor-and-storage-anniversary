// Client game test of the chest variants and the copper weathering stages. Each case summons a tame wolf without AI in
// front of the player, with a chest item in its save data. The test checks the variant and the stage that the client
// received, then takes a screenshot from the side and from behind. The screenshots are in
// build/run/clientGameTest/screenshots for a person to look at. The test compares no pixels.
package dev.satyrn.wolfarmor.gametest.client;

import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class ChestVariantClientGameTests implements FabricClientGameTest {
	/** One case. The item is the chest item of the wolf. The client must receive the variant and the stage. */
	private record Case(String name, String item, ChestVariant variant, CopperWeatheringStage weathering) {
	}

	private static final List<Case> CASES = List.of(
		new Case("01_plain", "chest", ChestVariant.PLAIN, CopperWeatheringStage.UNAFFECTED),
		new Case("02_trapped", "trapped_chest", ChestVariant.PLAIN, CopperWeatheringStage.UNAFFECTED),
		new Case("03_ender", "ender_chest", ChestVariant.ENDER, CopperWeatheringStage.UNAFFECTED),
		new Case("04_copper", "copper_chest", ChestVariant.COPPER, CopperWeatheringStage.UNAFFECTED),
		new Case("05_exposed", "exposed_copper_chest", ChestVariant.COPPER, CopperWeatheringStage.EXPOSED),
		new Case("06_weathered", "weathered_copper_chest", ChestVariant.COPPER, CopperWeatheringStage.WEATHERED),
		new Case("07_oxidized", "oxidized_copper_chest", ChestVariant.COPPER, CopperWeatheringStage.OXIDIZED),
		new Case("08_waxed_copper", "waxed_copper_chest", ChestVariant.COPPER, CopperWeatheringStage.UNAFFECTED),
		new Case("09_waxed_oxidized", "waxed_oxidized_copper_chest", ChestVariant.COPPER,
			CopperWeatheringStage.OXIDIZED));

	/** The mod data of a wolf with a chest item. A copper chest and an ender chest have 27 slots. */
	private static String data(Case test) {
		int size = test.variant() == ChestVariant.PLAIN ? 12 : 27;
		return "wolfarmor:{chest:1b,chest_item:{id:\"minecraft:" + test.item() + "\",count:1},size:" + size
			+ ",personality:\"normal\"}";
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule mob_griefing false");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("gamemode spectator @p");
			world.getServer().runCommand("gamerule send_command_feedback false");
			context.getInput().pressKey(options -> options.keyToggleGui);
			for (Case test : CASES) {
				for (int view = 0; view < 2; view++) {
					this.show(context, world, test, view);
				}
			}
		}
	}

	private void show(ClientGameTestContext context, TestSingleplayerContext world, Case test, int view) {
		// View 0 is the side of the wolf at yaw 0. View 1 is from behind and above, with the wolf at yaw 270.
		int wolfYaw = view == 0 ? 0 : 270;
		// The old wolf moves far away, so it does not stand in the next picture.
		world.getServer().runCommand("execute at @p as @e[type=minecraft:wolf,distance=..30] run tp @s ~ 300 ~");
		String nbt = "{NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[" + wolfYaw + ".0f,0.0f]," + data(test) + "}";
		world.getServer().runCommand("execute at @p run summon minecraft:wolf ~1.7 ~ ~ " + nbt);
		world.getServer().runCommand("execute at @p as @e[type=minecraft:wolf,limit=1,sort=nearest] run data modify entity @s"
			+ " Owner set from entity @p UUID");
		world.getServer().runCommand(view == 0 ? "tp @p ~ ~ ~ -90 22" : "tp @p ~ ~ ~ -90 35");
		world.getConnection().waitForChunksRender();
		world.getConnection().waitForClientboundEntityUpdates(EntityTypes.WOLF);
		context.waitFor(client -> client.level != null && client.player != null
			&& !client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).isEmpty());
		// The server sends the chest payload when the player tracks the wolf. The camera needs a few ticks to turn.
		context.waitTicks(25);
		ChestVariant variant = context.computeOnClient(client -> ClientChestStore.chestVariant(this.wolfId(client)));
		CopperWeatheringStage weathering =
			context.computeOnClient(client -> ClientChestStore.weathering(this.wolfId(client)));
		if (variant != test.variant() || weathering != test.weathering()) {
			throw new AssertionError(test.name() + ": the client has variant " + variant + " and stage " + weathering
				+ " and expected " + test.variant() + " and " + test.weathering());
		}
		context.takeScreenshot("chest_variant_" + test.name() + (view == 0 ? "_side" : "_rear"));
	}

	private int wolfId(net.minecraft.client.Minecraft client) {
		return client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).get(0).getId();
	}
}
