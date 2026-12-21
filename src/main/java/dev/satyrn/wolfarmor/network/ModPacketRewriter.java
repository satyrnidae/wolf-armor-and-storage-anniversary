// The packet rewriter of the mod. A player with the mod gets the packet as it is. A player without the mod gets the
// name data of the wolves rewritten, see NameRewrite.
package dev.satyrn.wolfarmor.network;

import dev.satyrn.wolfarmor.services.OutgoingPacketRewriter;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;

public final class ModPacketRewriter implements OutgoingPacketRewriter {
	@Override
	public Packet<?> rewrite(Packet<?> packet, ServerPlayer receiver) {
		if (ClientSupport.hasMod(receiver)) {
			return packet;
		}
		return NameRewrite.apply(packet, id -> receiver.level().getEntity(id));
	}
}
