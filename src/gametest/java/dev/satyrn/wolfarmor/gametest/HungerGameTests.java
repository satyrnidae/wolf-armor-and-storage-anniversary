// Game tests of wolf hunger. They cover the exhaustion gate: a tamed wolf tires, a wild wolf does not, and the hunger
// option turns the gate off. Exhaustion above 4 costs 1 saturation when the hunger of the wolf ticks.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class HungerGameTests {
	/** Exhaustion above 4 on a tamed wolf costs 1 saturation at the next hunger tick. */
	@SuppressWarnings("removal")
	@GameTest
	public void tamedWolfTires(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		float before = WolfHooks.of(wolf).hunger.saturation();
		boolean saved = WolfConfig.hunger;
		try {
			WolfConfig.hunger = true;
			((WolfHooks) wolf).wolfarmor$exhaust(5.0F);
		} finally {
			WolfConfig.hunger = saved;
		}
		WolfHooks.of(wolf).hunger.tick(wolf, helper.getLevel());
		helper.assertTrue(WolfHooks.of(wolf).hunger.saturation() == before - 1.0F,
			Component.literal("The saturation did not fall by 1."));
		helper.succeed();
	}

	/** A wild wolf takes no exhaustion. */
	@GameTest
	public void wildWolfDoesNotTire(GameTestHelper helper) {
		Wolf wolf = helper.spawn(EntityTypes.WOLF, 2, 1, 2);
		float before = WolfHooks.of(wolf).hunger.saturation();
		boolean saved = WolfConfig.hunger;
		try {
			WolfConfig.hunger = true;
			((WolfHooks) wolf).wolfarmor$exhaust(5.0F);
		} finally {
			WolfConfig.hunger = saved;
		}
		WolfHooks.of(wolf).hunger.tick(wolf, helper.getLevel());
		helper.assertTrue(WolfHooks.of(wolf).hunger.saturation() == before,
			Component.literal("The saturation of a wild wolf fell."));
		helper.succeed();
	}

	/** Without the hunger option, a tamed wolf takes no exhaustion. */
	@SuppressWarnings("removal")
	@GameTest
	public void hungerOptionOffStopsExhaustion(GameTestHelper helper) {
		ServerPlayer owner = helper.makeMockServerPlayerInLevel();
		Wolf wolf = TestKit.tamedWolf(helper, owner);
		float before = WolfHooks.of(wolf).hunger.saturation();
		boolean saved = WolfConfig.hunger;
		try {
			WolfConfig.hunger = false;
			((WolfHooks) wolf).wolfarmor$exhaust(5.0F);
		} finally {
			WolfConfig.hunger = saved;
		}
		WolfHooks.of(wolf).hunger.tick(wolf, helper.getLevel());
		helper.assertTrue(WolfHooks.of(wolf).hunger.saturation() == before,
			Component.literal("The saturation fell with the hunger option off."));
		helper.succeed();
	}
}
