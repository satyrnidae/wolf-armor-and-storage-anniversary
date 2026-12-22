// Short calls for the server game tests. A test spawns a tame wolf with a mock owner, then changes its gear the way the
// mod does.
package dev.satyrn.wolfarmor.gametest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.PlayerActions;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class TestKit {
	private TestKit() {
	}

	/** Spawns an adult wolf at a fixed place. The owner tames it. */
	public static Wolf tamedWolf(GameTestHelper helper, ServerPlayer owner) {
		Wolf wolf = helper.spawn(EntityTypes.WOLF, 2, 1, 2);
		wolf.tame(owner);
		return wolf;
	}

	/** Puts a stack in the body slot of the wolf. */
	public static void giveArmor(Wolf wolf, ItemStack armor) {
		wolf.setItemSlot(EquipmentSlot.BODY, armor);
	}

	/** Attaches a chest item the way the use of a chest does, and puts the stack in the first chest slot. */
	public static void giveChest(Wolf wolf, ItemStack chestItem, ItemStack content) {
		var data = WolfHooks.of(wolf);
		data.attachChest(chestItem);
		data.inventory().setItem(0, content);
	}

	/** Runs the use of the main hand item on the wolf as the player. Returns the result of the mod. */
	public static InteractionResult interact(ServerPlayer player, Wolf wolf, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return PlayerActions.use(player, wolf);
	}

	/** Saves the wolf and loads the data in a new wolf of the same level. The test must discard the new wolf. */
	public static Wolf saveAndLoad(GameTestHelper helper, Wolf wolf) {
		var registries = helper.getLevel().registryAccess();
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		wolf.saveWithoutId(output);
		Wolf copy = helper.spawn(EntityTypes.WOLF, 3, 1, 3);
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
		return copy;
	}
}
