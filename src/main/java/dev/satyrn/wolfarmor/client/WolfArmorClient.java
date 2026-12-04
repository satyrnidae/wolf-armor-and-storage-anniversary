// Client entrypoint. Registers the chest, mouth item and back item layers of the wolf, and receives the chest flag.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.client.gui.screens.WolfGui;
import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientMangudaiStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfDisplay;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfEffects;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfStatus;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.WolfBackItemLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.WolfChestLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.WolfMangudaiLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.layers.WolfMouthItemLayer;
import dev.satyrn.wolfarmor.client.renderer.entity.state.TotemSwing;
import dev.satyrn.wolfarmor.network.MangudaiPayload;
import dev.satyrn.wolfarmor.network.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.network.WolfChestPayload;
import dev.satyrn.wolfarmor.network.WolfDisplayPayload;
import dev.satyrn.wolfarmor.network.WolfEffectsPayload;
import dev.satyrn.wolfarmor.network.WolfStatusPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.WolfRenderer;

public final class WolfArmorClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof WolfRenderer wolfRenderer) {
				helper.register(new WolfChestLayer(wolfRenderer));
				helper.register(new WolfMouthItemLayer(wolfRenderer));
				helper.register(new WolfBackItemLayer(wolfRenderer));
				helper.register(new WolfMangudaiLayer(wolfRenderer));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(WolfChestPayload.TYPE,
			(payload, context) -> ClientChestStore.set(payload.wolfId(), payload.chest(), payload.kind()));
		ClientPlayNetworking.registerGlobalReceiver(OpenWolfGuiPayload.TYPE,
			(payload, context) -> WolfGui.expect(payload.containerId(), payload.wolfId(), payload.foodLevel(),
				payload.absorption(), payload.kind()));
		ClientPlayNetworking.registerGlobalReceiver(WolfDisplayPayload.TYPE,
			(payload, context) -> ClientWolfDisplay.set(payload.wolfId(), payload.display()));
		ClientPlayNetworking.registerGlobalReceiver(MangudaiPayload.TYPE,
			(payload, context) -> ClientMangudaiStore.set(payload));
		ClientPlayNetworking.registerGlobalReceiver(WolfEffectsPayload.TYPE,
			(payload, context) -> ClientWolfEffects.set(payload.wolfId(), payload.effects(),
				context.client().level == null ? 0L : context.client().level.getGameTime()));
		ClientPlayNetworking.registerGlobalReceiver(WolfStatusPayload.TYPE,
			(payload, context) -> ClientWolfStatus.set(payload));
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			ClientWolfStatus.remove(entity.getId());
			ClientMangudaiStore.remove(entity.getId());
			ClientWolfEffects.remove(entity.getId());
			ClientChestStore.remove(entity.getId());
			ClientWolfDisplay.remove(entity.getId());
		});
		WolfClientConfig.load();
		WolfCreativeTabs.register();
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientChestStore.clear();
			ClientWolfEffects.clear();
			ClientWolfDisplay.clear();
			ClientMangudaiStore.clear();
			ClientWolfStatus.clear();
			TotemSwing.clear();
			WolfGui.clear();
		});
	}
}
