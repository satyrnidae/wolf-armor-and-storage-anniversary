// Swaps the plain chest screen for the wolf screen when the server announced one. The logic is in ScreenOpener.
package dev.satyrn.wolfarmor.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.satyrn.wolfarmor.client.gui.screens.ScreenOpener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	// Wrap the create call, not the head of the method. The method first moves the packet to the client thread.
	@WrapOperation(
		method = "handleOpenScreen",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/MenuScreens;create"
			+ "(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/Minecraft;ILnet/minecraft/network/chat/Component;)V"))
	private void wolfarmor$openWolfScreen(MenuType<?> type, Minecraft minecraft, int containerId, Component title,
		Operation<Void> original) {
		if (!ScreenOpener.tryOpen(minecraft, containerId, type, title)) {
			original.call(type, minecraft, containerId, title);
		}
	}
}
