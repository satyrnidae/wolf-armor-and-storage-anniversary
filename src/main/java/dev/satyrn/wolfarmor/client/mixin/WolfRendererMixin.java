package dev.satyrn.wolfarmor.client.mixin;

import dev.satyrn.wolfarmor.client.ClientChestStore;
import dev.satyrn.wolfarmor.client.TotemSwing;
import dev.satyrn.wolfarmor.client.WolfExtras;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import dev.satyrn.wolfarmor.storage.WolfGear;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WolfRenderer.class)
public class WolfRendererMixin {
	// full descriptor, the generic bridge method of the same name would match a bare one
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/animal/wolf/Wolf;Lnet/minecraft/client/renderer/entity/state/WolfRenderState;F)V",
		at = @At("TAIL")
	)
	private void wolfarmor_client$extract(final Wolf entity, final WolfRenderState state, final float partialTicks, final CallbackInfo ci) {
		boolean hasChest = ClientChestStore.has(entity.getId());

		var resolver = Minecraft.getInstance().getItemModelResolver();
		ItemStackRenderState held = new ItemStackRenderState();
		// While the wolf eats, the server swaps the food into the main hand, so this shows the food too.
		// A shield or a totem in the main hand is drawn on the back or at the collar instead, as in the off hand.
		ItemStack shown = WolfGear.isBackItem(entity.getMainHandItem()) ? ItemStack.EMPTY : entity.getMainHandItem();
		resolver.updateForLiving(held, shown, ItemDisplayContext.GROUND, entity);
		boolean tool = shown.has(DataComponents.TOOL) || shown.has(DataComponents.WEAPON);

		ItemStackRenderState shield = new ItemStackRenderState();
		EquipmentSlot shieldSlot = WolfGear.shieldSlot(entity);
		resolver.updateForLiving(shield, shieldSlot == null ? ItemStack.EMPTY : entity.getItemBySlot(shieldSlot),
			ItemDisplayContext.GROUND, entity);

		ItemStackRenderState totem = new ItemStackRenderState();
		EquipmentSlot totemSlot = WolfGear.totemSlot(entity);
		resolver.updateForLiving(totem, totemSlot == null ? ItemStack.EMPTY : entity.getItemBySlot(totemSlot),
			ItemDisplayContext.GROUND, entity);
		float[] swing = totemSlot != null ? TotemSwing.get(entity, partialTicks) : new float[2];

		((FabricRenderState) state).setData(WolfExtras.KEY,
			new WolfExtras(hasChest, held, shield, totem, swing[0], swing[1], tool));
	}
}
