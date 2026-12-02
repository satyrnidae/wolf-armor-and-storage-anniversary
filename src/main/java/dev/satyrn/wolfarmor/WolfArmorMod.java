// Main entrypoint of the Wolf Armor and Storage mod. Required on the server, optional on a client.
// The mod registers no block, item, entity or menu type, so a vanilla client can join.
package dev.satyrn.wolfarmor;

import dev.satyrn.wolfarmor.net.OpenWolfGuiPayload;
import net.fabricmc.api.ModInitializer;
import dev.satyrn.wolfarmor.storage.WolfChest;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WolfArmorMod implements ModInitializer {
	public static final String MOD_ID = "wolfarmor";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(OpenWolfGuiPayload.TYPE, OpenWolfGuiPayload.CODEC);
		// Phase 2 only. Phase 3 adds the chest flag, and this opens the menu for a wolf that has one.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Wolf wolf)
				|| !(player instanceof ServerPlayer serverPlayer) || !player.getMainHandItem().isEmpty()
				|| !WolfChest.canOpen(serverPlayer, wolf)) {
				return InteractionResult.PASS;
			}
			WolfChest.open(serverPlayer, wolf);
			return InteractionResult.SUCCESS_SERVER;
		});
		LOGGER.info("Wolves can carry things.");
	}
}
