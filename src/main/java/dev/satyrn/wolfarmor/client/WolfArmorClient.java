// Client entrypoint. Registers the chest, mouth item and back item layers of the wolf, and receives the chest flag.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.client.layer.WolfBackItemLayer;
import dev.satyrn.wolfarmor.client.layer.WolfChestLayer;
import dev.satyrn.wolfarmor.client.layer.WolfMangudaiLayer;
import dev.satyrn.wolfarmor.client.layer.WolfMouthItemLayer;
import dev.satyrn.wolfarmor.net.MangudaiPayload;
import dev.satyrn.wolfarmor.net.OpenWolfGuiPayload;
import dev.satyrn.wolfarmor.net.WolfChestPayload;
import dev.satyrn.wolfarmor.net.WolfDisplayPayload;
import dev.satyrn.wolfarmor.net.WolfEffectsPayload;
import dev.satyrn.wolfarmor.net.WolfStatusPayload;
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
			(payload, context) -> ClientChestStore.set(payload.wolfId(), payload.chest()));
		ClientPlayNetworking.registerGlobalReceiver(OpenWolfGuiPayload.TYPE,
			(payload, context) -> WolfGui.expect(payload.containerId(), payload.wolfId(), payload.foodLevel(),
				payload.absorption()));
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
