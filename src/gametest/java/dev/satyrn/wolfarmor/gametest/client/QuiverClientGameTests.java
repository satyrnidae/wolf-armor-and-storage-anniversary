// Client game test of the quiver and the gear of a wolf. Each case summons a tame wolf without AI in front of the
// player, sets its gear with /data merge, checks the quiver state that the client received, and takes a screenshot.
// The screenshots are in build/run/clientGameTest/screenshots for a person to look at.
package dev.satyrn.wolfarmor.gametest.client;

import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfDisplay;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class QuiverClientGameTests implements FabricClientGameTest {
	private static final String BOW = "{id:\"minecraft:bow\",count:1}";
	private static final String CROSSBOW = "{id:\"minecraft:crossbow\",count:1}";
	private static final String MANGUDAI_BOW = "{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":"
		+ "{\"wolfarmor:mangudai\":1}}}";

	/** The case with a Mangudai rider. The rider appears only while the wolf has a target. */
	private static final String RIDER_CASE = "11_mangudai_rider_moves_quiver";

	private static final String TIPPED_REGENERATION = "{id:\"minecraft:tipped_arrow\",count:30,components:"
		+ "{\"minecraft:potion_contents\":{potion:\"minecraft:regeneration\"}}}";
	private static final String TIPPED_HARMING = "{id:\"minecraft:tipped_arrow\",count:30,components:"
		+ "{\"minecraft:potion_contents\":{potion:\"minecraft:harming\"}}}";

	/** One case. The quiver is the state that the client must receive, -1 for no quiver. */
	private record Case(String name, String nbt, int quiver, String ammo, String rig) {
		Case(String name, String nbt, int quiver) {
			this(name, nbt, quiver, null, null);
		}

		Case(String name, String nbt, int quiver, String ammo) {
			this(name, nbt, quiver, ammo, null);
		}
	}

	private static String stack(String id, int count) {
		return "{id:\"minecraft:" + id + "\",count:" + count + "}";
	}

	/** The mod data of a wolf with a chest of a kind and arrows in the first slot. */
	private static String chest(String chestId, int arrows) {
		String items = arrows > 0 ? "Items:[{Slot:0b,id:\"minecraft:arrow\",count:" + arrows + "}]," : "";
		int size = chestId.contains("copper") || chestId.equals("ender_chest") ? 27 : 12;
		return "wolfarmor:{chest:1b,chest_item:" + stack(chestId, 1) + ",size:" + size + "," + items + "personality:\"normal\"}";
	}

	/** The NBT of the item display of a quiver. The matrix is the placement of the rig, in the order of the saved data. */
	private static String rig(String style, int count, boolean sitting, boolean rider, String potion) {
		org.joml.Matrix4f matrix = QuiverParts.frame(sitting);
		StringBuilder numbers = new StringBuilder();
		for (int row = 0; row < 4; row++) {
			for (int column = 0; column < 4; column++) {
				numbers.append(matrix.getRowColumn(row, column)).append("f,");
			}
		}
		String model = QuiverParts.modelName(QuiverParts.Style.valueOf(style.toUpperCase(java.util.Locale.ROOT)), count,
			rider);
		String item = style.equals("tipped")
			? "{id:\"minecraft:tipped_arrow\",count:1,components:{\"minecraft:item_model\":\"wolfarmor:" + model
				+ "\",\"minecraft:potion_contents\":{potion:\"minecraft:" + potion + "\"}}}"
			: "{id:\"minecraft:arrow\",count:1,components:{\"minecraft:item_model\":\"wolfarmor:" + model + "\"}}";
		return "item:" + item + ",item_display:\"none\",transformation:[" + numbers + "]";
	}

	private static String equip(String main, String off, String body) {
		StringBuilder sb = new StringBuilder("equipment:{");
		if (main != null) {
			sb.append("mainhand:").append(main).append(',');
		}
		if (off != null) {
			sb.append("offhand:").append(off).append(',');
		}
		if (body != null) {
			sb.append("body:").append(body).append(',');
		}
		return sb.append('}').toString();
	}

	/** The number of arrows of a full quiver. */
	private static final int ALL = QuiverParts.ARROWS.size();

	/** The number of arrows that the quiver shows for some ammo. */
	private static int shown(int ammo) {
		return DisplayItems.quiverState(ammo, 64, false);
	}

	private static final List<Case> CASES = List.of(
		new Case("01_bare", "", -1),
		new Case("02_bow_no_ammo_empty_quiver", equip(BOW, null, null), 0),
		new Case("03_offhand_10_arrows", equip(null, stack("arrow", 10), null), shown(10)),
		new Case("04_offhand_30_arrows", equip(null, stack("arrow", 30), null), shown(30)),
		new Case("05_offhand_64_chest_10_arrows", equip(null, stack("arrow", 64), null) + "," + chest("chest", 10),
			shown(74)),
		new Case("06_plain_chest_25_arrows", chest("chest", 25), shown(25)),
		new Case("07_ender_chest_arrows_hidden", chest("ender_chest", 64), -1),
		new Case("08_copper_chest_offhand_10", equip(null, stack("arrow", 10), null) + "," + chest("copper_chest", 64),
			shown(10)),
		new Case("09_sitting_30_arrows", "Sitting:1b," + equip(null, stack("arrow", 30), null), shown(30)),
		new Case("10_crossbow_offhand_rockets", equip(CROSSBOW, stack("firework_rocket", 64), null), shown(64)),
		new Case(RIDER_CASE, equip(MANGUDAI_BOW, stack("arrow", 30), null), shown(30)),
		new Case(RIDER_CASE + "_chest", equip(MANGUDAI_BOW, stack("arrow", 64), null) + "," + chest("chest", 10), shown(74)),
		new Case("12_shield_offhand_chest_arrows_moved", equip(null, stack("shield", 1), null) + "," + chest("chest", 30),
			shown(30)),
		new Case("12_shield_mainhand_offhand_arrows_moved", equip(stack("shield", 1), stack("arrow", 30), null),
			shown(30)),
		new Case("13_totem_offhand_bare", equip(null, stack("totem_of_undying", 1), null), -1),
		new Case("14_armor_and_full_quiver", equip(null, stack("arrow", 64), stack("diamond_wolf_armor", 1)), shown(64)),
		new Case("15_sword_main_chest_arrows", equip(stack("iron_sword", 1), null, null) + "," + chest("chest", 5),
			shown(5)),
		new Case("16_spectral_arrows", equip(null, stack("spectral_arrow", 30), null),
			shown(30), "minecraft:spectral_arrow"),
		new Case("17_tipped_arrows_regeneration", equip(null, TIPPED_REGENERATION, null),
			shown(30), "minecraft:tipped_arrow"),
		new Case("18_tipped_arrows_harming", equip(null, TIPPED_HARMING, null), shown(30), "minecraft:tipped_arrow"),
		// The cases of the display entity. The wolf has no quiver, and an item display shows what a client without the
		// mod sees. The item display has the model of the pack and the placement of DisplayRig.
		new Case("19_rig_all_arrows", "", -1, null, rig("arrow", ALL, false, false, null)),
		new Case("20_rig_arrows_1", "", -1, null, rig("arrow", 1, false, false, null)),
		new Case("21_rig_empty", "", -1, null, rig("arrow", 0, false, false, null)),
		new Case("22_rig_all_spectral", "", -1, null, rig("spectral", ALL, false, false, null)),
		new Case("23_rig_all_tipped_regeneration", "", -1, null, rig("tipped", ALL, false, false, "regeneration")),
		new Case("24_rig_tipped_harming_2", "", -1, null, rig("tipped", 2, false, false, "harming")),
		new Case("25_rig_sitting_all_arrows", "Sitting:1b", -1, null, rig("arrow", ALL, true, false, null)),
		new Case("26_rig_rider_all_arrows", "", -1, null, rig("arrow", ALL, false, true, null)));

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule mob_griefing false");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runCommand("gamemode spectator @p");
			world.getServer().runCommand("gamerule send_command_feedback false");
			context.getInput().pressKey(options -> options.keyToggleGui);
			// The wolf stands 2.3 blocks east of the player. In the first view it faces south, so the camera sees its side.
			// In the second view it faces east, away from the camera.
			for (Case test : CASES) {
				// Views 0 to 2 look at the side, the rear and the top. View 3 looks at the front, so the wolf faces the camera.
				for (int view = 0; view < 4; view++) {
					this.show(context, world, test, view);
				}
			}
		}
	}

	private void show(ClientGameTestContext context, TestSingleplayerContext world, Case test, int view) {
		// Side view with the wolf at yaw 0, and a view from behind and above with the wolf at yaw 270, which looks along the
		// the spine.
		int wolfYaw = view == 1 ? 270 : view == 3 ? 90 : 0;
		// A kill makes a cloud of particles. The old wolf moves far away, so no cloud hides the next picture.
		world.getServer().runCommand("execute at @p as @e[type=minecraft:wolf,distance=..30] run tp @s ~ 300 ~");
		world.getServer().runCommand("kill @e[type=minecraft:item_display]");
		String nbt = "{NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Rotation:[" + wolfYaw + ".0f,0.0f]"
			+ (test.nbt().isEmpty() ? "" : "," + test.nbt()) + "}";
		world.getServer().runCommand("execute at @p run summon minecraft:wolf " + (view == 2 ? "~0.3" : "~1.7") + " ~ ~ " + nbt);
		if (test.rig() != null) {
			// The display stands where the wolf stands. The transformation has the offset of the ride cancelled already.
			world.getServer().runCommand("execute at @p run summon minecraft:item_display " + (view == 2 ? "~0.3" : "~1.7")
				+ " ~ ~ {Rotation:[" + wolfYaw + ".0f,0.0f]," + test.rig() + "}");
		}
		world.getServer().runCommand("execute at @p as @e[type=minecraft:wolf,limit=1,sort=nearest] run data modify entity @s Owner set from"
			+ " entity @p UUID");
		world.getServer().runCommand(view == 0 ? "tp @p ~ ~ ~ -90 22" : view == 1 ? "tp @p ~ ~ ~ -90 35"
			: view == 2 ? "tp @p ~ ~ ~ -90 80" : "tp @p ~ ~ ~ -90 12");
		world.getConnection().waitForChunksRender();
		world.getConnection().waitForClientboundEntityUpdates(EntityTypes.WOLF);
		context.waitFor(client -> client.level != null && client.player != null
			&& !client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).isEmpty());
		if (test.name().startsWith(RIDER_CASE)) {
			this.giveTarget(world);
		}
		// The server sends the display data twice each second. The camera needs a few ticks to turn.
		context.waitTicks(25);
		if (test.name().startsWith(RIDER_CASE) && !world.getServer().computeOnServer(server -> {
			var player = server.getPlayerList().getPlayers().get(0);
			return player.level().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(8.0)).stream()
				.anyMatch(wolf -> WolfHooks.of(wolf).mangudai.present());
		})) {
			throw new AssertionError(test.name() + ": the wolf has no rider");
		}
		int quiver = context.computeOnClient(client -> {
			Wolf wolf = client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).get(0);
			return ClientWolfDisplay.get(wolf.getId()).quiver();
		});
		if (test.rig() != null) {
			long displays = context.computeOnClient(client -> {
				long count = 0;
				for (var entity : client.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.Display.ItemDisplay) {
						count++;
					}
				}
				return count;
			});
			if (displays != 1) {
				throw new AssertionError(test.name() + ": the client has " + displays + " item displays and expected 1. The data was "
					+ test.rig());
			}
		}
		if (test.ammo() != null) {
			String ammo = context.computeOnClient(client -> {
				Wolf wolf = client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).get(0);
				return net.minecraft.core.registries.BuiltInRegistries.ITEM
					.getKey(ClientWolfDisplay.get(wolf.getId()).ammo().getItem()).toString();
			});
			if (!ammo.equals(test.ammo())) {
				throw new AssertionError(test.name() + ": the client has ammo " + ammo + " and expected " + test.ammo());
			}
		}
		if (quiver != test.quiver()) {
			throw new AssertionError(test.name() + ": the client has quiver state " + quiver + " and expected "
				+ test.quiver() + ". The wolf data was " + test.nbt());
		}
		context.takeScreenshot(test.name() + (view == 0 ? "_side" : view == 1 ? "_rear" : view == 2 ? "_top" : "_front"));
		// The pig goes away, so it is not in the pictures of the next case.
		world.getServer().runCommand("execute at @p run tp @e[type=minecraft:pig] ~ 300 ~");
	}

	/** Gives the wolf a pig behind it as its target. The wolf has no AI, so the target stays. */
	private void giveTarget(TestSingleplayerContext world) {
		world.getServer().runCommand("execute at @p run summon minecraft:pig ~10 ~ ~3 {NoAI:1b}");
		world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().get(0);
			Wolf wolf = player.level().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(8.0)).get(0);
			Pig pig = player.level().getEntitiesOfClass(Pig.class, player.getBoundingBox().inflate(16.0)).get(0);
			wolf.setTarget(pig);
		});
	}
}
