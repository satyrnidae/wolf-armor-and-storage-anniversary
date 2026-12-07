// Server game tests of the mod. The tests run in a real server level with the build task.
package dev.satyrn.wolfarmor.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class WolfGameTests {
	/** A wolf spawns in the test level and is alive. */
	@GameTest
	public void smoke(GameTestHelper helper) {
		Wolf wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
		helper.assertTrue(wolf.isAlive(), Component.literal("The wolf is not alive."));
		helper.succeed();
	}
}
