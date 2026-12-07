// Client game test that joins a world with the mod. It spawns a wolf, waits for the client to receive it and takes a
// screenshot for a person to look at. The test compares no pixels.
package dev.satyrn.wolfarmor.gametest.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class JoinClientGameTests implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			// The picture must not depend on the time of day.
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("summon minecraft:wolf ~3 ~ ~");
			// Yaw -90 faces east, toward the wolf at +x. Pitch 20 looks a little down at the wolf.
			world.getServer().runCommand("tp @p ~ ~ ~ -90 20");
			world.getConnection().waitForChunksRender();
			world.getConnection().waitForClientboundEntityUpdates(EntityTypes.WOLF);
			// The predicate runs on the client thread. The wait fails the test if no wolf arrives in time.
			context.waitFor(client -> client.level != null && client.player != null
				&& !client.level.getEntitiesOfClass(Wolf.class, client.player.getBoundingBox().inflate(8.0)).isEmpty());
			// The client needs a few ticks to turn the camera after the teleport.
			context.waitTicks(5);
			context.takeScreenshot("join_and_layers");
		}
	}
}
