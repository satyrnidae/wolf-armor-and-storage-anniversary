// Smoke game test. It proves that the game test setup runs a test in a real server level.
package dev.satyrn.wolfarmor.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class SmokeGameTests {
	/** A wolf spawns in the test level and is alive. */
	@GameTest
	public void wolfSpawns(GameTestHelper helper) {
		Wolf wolf = helper.spawn(EntityTypes.WOLF, 1, 1, 1);
		helper.assertTrue(wolf.isAlive(), Component.literal("The wolf is not alive."));
		helper.succeed();
	}
}
