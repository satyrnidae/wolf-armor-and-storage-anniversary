// Main entrypoint of the Wolf Armor and Storage mod. Required on the server, optional on a client.
// The mod registers no block, item, entity or menu type, so a vanilla client can join.
package dev.satyrn.wolfarmor;

import dev.satyrn.wolfarmor.net.OpenWolfGuiPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WolfArmorMod implements ModInitializer {
	public static final String MOD_ID = "wolfarmor";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(OpenWolfGuiPayload.TYPE, OpenWolfGuiPayload.CODEC);
		LOGGER.info("Wolves can carry things.");
	}
}
