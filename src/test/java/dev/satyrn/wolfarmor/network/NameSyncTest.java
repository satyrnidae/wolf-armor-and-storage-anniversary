// Checks the throttle of the heart sends and the round trip of the status payload.
package dev.satyrn.wolfarmor.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class NameSyncTest {
	@Test
	void sameKeyIsNeverDue() {
		assertFalse(NameSync.healthDue("0/10/0", "0/10/0", 100L));
	}

	@Test
	void changeWaitsFiveTicks() {
		assertFalse(NameSync.healthDue("0/10/0", "0/9/0", 4L));
		assertTrue(NameSync.healthDue("0/10/0", "0/9/0", 5L));
	}

	@Test
	void changeToOrFromNullIsDueAtOnce() {
		assertTrue(NameSync.healthDue("0/10/0", null, 0L));
		assertTrue(NameSync.healthDue(null, "0/10/0", 0L));
	}

	@Test
	void payloadRoundTrips() {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		WolfStatusPayload sent = new WolfStatusPayload(7, -1, 35, 6, WolfStatus.POISON | WolfStatus.HUNGER);
		WolfStatusPayload.CODEC.encode(buf, sent);
		assertEquals(sent, WolfStatusPayload.CODEC.decode(buf));
	}
}
