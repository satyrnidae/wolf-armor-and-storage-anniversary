// Client entrypoint. Registers the chest, mouth item and back item layers of the wolf, and receives the chest flag.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.client.gui.screens.ScreenOpener;
import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientMangudaiStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfDisplay;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfEffects;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfStatus;
import dev.satyrn.wolfarmor.client.multiplayer.QuiverParticles;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.BackItemLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.ChestLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.MangudaiLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.MouthItemLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.QuiverLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.state.TotemSwing;
import dev.satyrn.wolfarmor.network.ChestPayload;
import dev.satyrn.wolfarmor.network.DisplayPayload;
import dev.satyrn.wolfarmor.network.EffectsPayload;
import dev.satyrn.wolfarmor.network.MangudaiPayload;
import dev.satyrn.wolfarmor.network.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.network.StatusPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.WolfRenderer;

public final class WolfArmorClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof WolfRenderer wolfRenderer) {
				helper.register(new ChestLayer(wolfRenderer));
				helper.register(new QuiverLayer(wolfRenderer));
				helper.register(new MouthItemLayer(wolfRenderer));
				helper.register(new BackItemLayer(wolfRenderer));
				helper.register(new MangudaiLayer(wolfRenderer));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(ChestPayload.TYPE,
			(payload, context) -> ClientChestStore.set(payload.wolfId(), payload.chest(), payload.chestVariant(), payload.weathering()));
		ClientPlayNetworking.registerGlobalReceiver(OpenWolfGuiPayload.TYPE,
			(payload, context) -> ScreenOpener.expect(payload.containerId(), payload.wolfId(), payload.foodLevel(),
				payload.absorption(), payload.chestVariant()));
		ClientPlayNetworking.registerGlobalReceiver(DisplayPayload.TYPE,
			(payload, context) -> ClientWolfDisplay.set(payload.wolfId(), payload.display()));
		ClientPlayNetworking.registerGlobalReceiver(MangudaiPayload.TYPE,
			(payload, context) -> ClientMangudaiStore.set(payload));
		ClientPlayNetworking.registerGlobalReceiver(EffectsPayload.TYPE,
			(payload, context) -> ClientWolfEffects.set(payload.wolfId(), payload.effects(),
				context.client().level == null ? 0L : context.client().level.getGameTime()));
		ClientPlayNetworking.registerGlobalReceiver(StatusPayload.TYPE,
			(payload, context) -> ClientWolfStatus.set(payload));
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			ClientWolfStatus.remove(entity.getId());
			ClientMangudaiStore.remove(entity.getId());
			ClientWolfEffects.remove(entity.getId());
			ClientChestStore.remove(entity.getId());
			ClientWolfDisplay.remove(entity.getId());
		});
		ClientTickEvents.END_LEVEL_TICK.register(QuiverParticles::tick);
		CreativeTabs.register();
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientChestStore.clear();
			ClientWolfEffects.clear();
			ClientWolfDisplay.clear();
			ClientMangudaiStore.clear();
			ClientWolfStatus.clear();
			TotemSwing.clear();
			ScreenOpener.clear();
		});
	}
}
