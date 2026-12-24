// Checks that the open payload keeps the chest variant through its codec.
package dev.satyrn.wolfarmor.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class OpenWolfGuiPayloadTest {
	private static OpenWolfGuiPayload roundTrip(OpenWolfGuiPayload payload) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		OpenWolfGuiPayload.CODEC.encode(buf, payload);
		return OpenWolfGuiPayload.CODEC.decode(buf);
	}

	@Test
	void plainKindRoundTrips() {
		OpenWolfGuiPayload payload = new OpenWolfGuiPayload(3, 77, -1, 4, 0);
		assertEquals(payload, roundTrip(payload));
	}

	@Test
	void enderKindRoundTrips() {
		OpenWolfGuiPayload payload = new OpenWolfGuiPayload(9, 12, 18, 0, 1);
		assertEquals(payload, roundTrip(payload));
	}

	@Test
	void copperKindRoundTrips() {
		OpenWolfGuiPayload payload = new OpenWolfGuiPayload(5, 31, 10, 2, 2);
		assertEquals(payload, roundTrip(payload));
	}

	@Test
	void idHasTheCopperVersion() {
		// A client with an older version cannot read kind 2. The new id makes the server give that client the plain menu.
		assertEquals("wolfarmor:open_gui_3", OpenWolfGuiPayload.TYPE.id().toString());
	}
}
