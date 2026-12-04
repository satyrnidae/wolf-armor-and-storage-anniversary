// Main entrypoint of the Wolf Armor and Storage mod. Required on the server, optional on a client.
// The mod registers no block, item, entity or menu type, so a vanilla client can join.
package dev.satyrn.wolfarmor;

import dev.satyrn.wolfarmor.loot.DungeonLoot;
import dev.satyrn.wolfarmor.display.DisplayRig;
import dev.satyrn.wolfarmor.net.ChestSync;
import dev.satyrn.wolfarmor.net.MangudaiPayload;
import dev.satyrn.wolfarmor.net.MangudaiSync;
import dev.satyrn.wolfarmor.net.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.net.RemoveChestPayload;
import dev.satyrn.wolfarmor.net.StatusSync;
import dev.satyrn.wolfarmor.net.WolfChestPayload;
import dev.satyrn.wolfarmor.net.WolfStatusPayload;
import dev.satyrn.wolfarmor.net.DisplaySync;
import dev.satyrn.wolfarmor.net.WolfDisplayPayload;
import dev.satyrn.wolfarmor.net.WolfEffectsPayload;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.api.ModInitializer;
import dev.satyrn.wolfarmor.storage.WolfActions;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import dev.satyrn.wolfarmor.config.WolfConfig;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WolfArmorMod implements ModInitializer {
	public static final String MOD_ID = "wolfarmor";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		WolfConfig.load();
		DungeonLoot.register();
		PayloadTypeRegistry.clientboundPlay().register(OpenWolfGuiPayload.TYPE, OpenWolfGuiPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfChestPayload.TYPE, WolfChestPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfEffectsPayload.TYPE, WolfEffectsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfDisplayPayload.TYPE, WolfDisplayPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MangudaiPayload.TYPE, MangudaiPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfStatusPayload.TYPE, WolfStatusPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoveChestPayload.TYPE, RemoveChestPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RemoveChestPayload.TYPE,
			(payload, context) -> WolfActions.removeChestFromMenu(context.player(), payload.wolfId()));
		EntityTrackingEvents.START_TRACKING.register((tracked, player) -> {
			if (tracked instanceof Wolf wolf) {
				ChestSync.send(player, wolf);
				DisplaySync.send(player, wolf);
				MangudaiSync.send(player, wolf);
				StatusSync.send(player, wolf);
			}
		});
		EntityTrackingEvents.STOP_TRACKING.register((tracked, player) -> {
			if (tracked instanceof Wolf wolf) {
				DisplayRig.untrack(player, wolf);
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Wolf wolf)
				|| !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			return WolfActions.use(serverPlayer, wolf);
		});
		LOGGER.info("Wolves can carry things.");
	}
}
