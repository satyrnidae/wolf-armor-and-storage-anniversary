// Main entrypoint of the Wolf Armor and Storage mod. Required on the server, optional on a client.
// The mod registers no block, item, entity or menu type, so a vanilla client can join.
package dev.satyrn.wolfarmor;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.mixin.EntityAccessor;
import dev.satyrn.wolfarmor.network.ChestSync;
import dev.satyrn.wolfarmor.network.DisplaySync;
import dev.satyrn.wolfarmor.network.MangudaiPayload;
import dev.satyrn.wolfarmor.network.MangudaiSync;
import dev.satyrn.wolfarmor.network.ModPacketRewriter;
import dev.satyrn.wolfarmor.network.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.network.RemoveChestPayload;
import dev.satyrn.wolfarmor.network.StatusSync;
import dev.satyrn.wolfarmor.network.WolfChestPayload;
import dev.satyrn.wolfarmor.network.WolfDisplayPayload;
import dev.satyrn.wolfarmor.network.WolfEffectsPayload;
import dev.satyrn.wolfarmor.network.WolfStatusPayload;
import dev.satyrn.wolfarmor.server.commands.WolfPersonalityCommand;
import dev.satyrn.wolfarmor.services.EntityNameAccess;
import dev.satyrn.wolfarmor.services.WolfArmorServices;
import dev.satyrn.wolfarmor.world.entity.DisplayRig;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.ModOrbAttraction;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfActions;
import dev.satyrn.wolfarmor.world.level.storage.loot.DungeonLoot;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import dev.satyrn.wolfarmor.world.item.crafting.NetheriteUpgrade;
import dev.satyrn.wolfarmor.world.item.enchantment.ModEnchantRules;
import dev.satyrn.wolfarmor.world.item.enchantment.WolfEnchantments;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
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
		WolfConfig.load();
		WolfArmorServices.enchantRules(new ModEnchantRules());
		WolfArmorServices.smithingFix(NetheriteUpgrade::fix);
		WolfArmorServices.packetRewriter(new ModPacketRewriter());
		WolfArmorServices.orbAttraction(new ModOrbAttraction());
		WolfArmorServices.entityNames(new EntityNameAccess() {
			@Override
			public EntityDataAccessor<Optional<Component>> customName() {
				return EntityAccessor.wolfarmor$customName();
			}

			@Override
			public EntityDataAccessor<Boolean> customNameVisible() {
				return EntityAccessor.wolfarmor$customNameVisible();
			}
		});
		DungeonLoot.register();
		CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> WolfEnchantments.reload(registries));
		PayloadTypeRegistry.clientboundPlay().register(OpenWolfGuiPayload.TYPE, OpenWolfGuiPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfChestPayload.TYPE, WolfChestPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfEffectsPayload.TYPE, WolfEffectsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfDisplayPayload.TYPE, WolfDisplayPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MangudaiPayload.TYPE, MangudaiPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WolfStatusPayload.TYPE, WolfStatusPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoveChestPayload.TYPE, RemoveChestPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RemoveChestPayload.TYPE,
			(payload, context) -> WolfActions.removeChestFromMenu(context.player(), payload.wolfId()));
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			WolfPersonalityCommand.register(dispatcher));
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
