// Rewrites a packet before the server sends it to a player. The packet listener mixin calls this interface only.
package dev.satyrn.wolfarmor.services;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;

@FunctionalInterface
public interface OutgoingPacketRewriter {
	/** The packet to send to the receiver. Returns the same packet if nothing changes. */
	Packet<?> rewrite(Packet<?> packet, ServerPlayer receiver);
}
