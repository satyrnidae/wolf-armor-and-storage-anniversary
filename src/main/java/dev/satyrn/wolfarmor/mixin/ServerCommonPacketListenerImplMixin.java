// Rewrites the name data of wolves before the server sends a packet to a client without the mod.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.services.WolfArmorServices;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerCommonPacketListenerImplMixin {
	@ModifyVariable(
		method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
		at = @At("HEAD"), argsOnly = true)
	private Packet<?> wolfarmor$rewrite(Packet<?> packet) {
		if ((Object) this instanceof ServerGamePacketListenerImpl game) {
			return WolfArmorServices.packetRewriter().rewrite(packet, game.getPlayer());
		}
		return packet;
	}
}
