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

		ItemStackRenderState held = new ItemStackRenderState();
		// While the wolf eats, the server swaps the food into the main hand, so this shows the food too.
		ItemStack shown = entity.getMainHandItem();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(held, shown, ItemDisplayContext.GROUND, entity);
		boolean tool = shown.has(DataComponents.TOOL) || shown.has(DataComponents.WEAPON);

		ItemStackRenderState back = new ItemStackRenderState();
		ItemStack offhand = entity.getOffhandItem();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(back, offhand, ItemDisplayContext.GROUND, entity);
		boolean shield = offhand.has(DataComponents.BLOCKS_ATTACKS);
		float[] swing = !offhand.isEmpty() && !shield ? TotemSwing.get(entity, partialTicks) : new float[2];

		((FabricRenderState) state).setData(WolfExtras.KEY, new WolfExtras(hasChest, held, back, shield, swing[0], swing[1], tool));
	}
}
