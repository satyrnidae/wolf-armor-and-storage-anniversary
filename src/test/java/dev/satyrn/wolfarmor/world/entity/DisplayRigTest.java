// Checks the packets of the display rig. A move of the wolf must cost no position packet. A turn costs a packet that
// changes only the yaw.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.world.entity.Relative;
import org.junit.jupiter.api.Test;

class DisplayRigTest {
	@Test
	void yawPacketKeepsThePosition() {
		var packet = DisplayRig.yawPacket(5, 90.0F);
		assertEquals(Set.of(Relative.X, Relative.Y, Relative.Z), packet.relatives());
		assertEquals(90.0F, packet.change().yRot());
		assertEquals(0.0D, packet.change().position().lengthSqr());
	}

	@Test
	void yawIsDueOnlyOnAChange() {
		assertTrue(DisplayRig.yawDue(Float.NaN, 0.0F));
		assertFalse(DisplayRig.yawDue(30.0F, 30.0F));
		assertTrue(DisplayRig.yawDue(30.0F, 31.0F));
	}
}
