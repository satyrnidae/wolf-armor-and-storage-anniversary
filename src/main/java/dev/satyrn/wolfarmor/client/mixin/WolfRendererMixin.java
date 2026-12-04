package dev.satyrn.wolfarmor.client.mixin;

import dev.satyrn.wolfarmor.client.ClientChestStore;
import dev.satyrn.wolfarmor.client.ClientMangudaiStore;
import dev.satyrn.wolfarmor.client.ClientWolfDisplay;
import dev.satyrn.wolfarmor.client.MangudaiPose;
import dev.satyrn.wolfarmor.net.MangudaiPayload;
import dev.satyrn.wolfarmor.storage.MangudaiTiming;
import net.minecraft.resources.Identifier;
import dev.satyrn.wolfarmor.storage.WolfDisplay;
import dev.satyrn.wolfarmor.client.TotemSwing;
import dev.satyrn.wolfarmor.client.WolfExtras;
import dev.satyrn.wolfarmor.display.WolfPlacement;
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
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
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
		ItemStack mainHand = entity.getMainHandItem();
		// The server found the bow, the side tools and the charm in all slots of the wolf, the chest too.
		WolfDisplay display = ClientWolfDisplay.get(entity.getId());
		// A pickaxe, a shovel or a hoe is not a weapon of a wolf. It hangs from the side of the mane.
		boolean hangs = mainHand.is(ItemTags.PICKAXES) || mainHand.is(ItemTags.SHOVELS) || mainHand.is(ItemTags.HOES);
		ItemStack shown = WolfGear.isBackItem(mainHand) || hangs ? ItemStack.EMPTY : mainHand;
		ItemStackRenderState slung = new ItemStackRenderState();
		// A spear or a trident on the back uses the long held model.
		boolean polearm = WolfGear.isPolearm(display.slung());
		resolver.updateForLiving(slung, display.slung(),
			polearm ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.GROUND, entity);
		ItemStackRenderState hung = new ItemStackRenderState();
		resolver.updateForLiving(hung, display.side1(), ItemDisplayContext.GROUND, entity);
		ItemStackRenderState hung2 = new ItemStackRenderState();
		resolver.updateForLiving(hung2, display.side2(), ItemDisplayContext.GROUND, entity);
		boolean trident = shown.is(Items.TRIDENT);
		boolean spear = !trident && shown.is(ItemTags.SPEARS);
		// A spear or a trident uses the model of the player hand, which has the pose that points the tip forward.
		resolver.updateForLiving(held, shown,
			spear || trident ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.GROUND, entity);
		boolean tool = shown.has(DataComponents.TOOL) || shown.has(DataComponents.WEAPON);

		ItemStackRenderState shield = new ItemStackRenderState();
		EquipmentSlot shieldSlot = WolfGear.shieldSlot(entity);
		resolver.updateForLiving(shield, shieldSlot == null ? ItemStack.EMPTY : entity.getItemBySlot(shieldSlot),
			ItemDisplayContext.GROUND, entity);

		ItemStackRenderState totem = new ItemStackRenderState();
		resolver.updateForLiving(totem, display.charm(), ItemDisplayContext.GROUND, entity);
		float[] swing = !display.charm().isEmpty() ? TotemSwing.get(entity, partialTicks) : new float[2];

		MangudaiPose rider = null;
		MangudaiPayload riderData = ClientMangudaiStore.get(entity.getId());
		if (riderData != null && !entity.isBaby() && !riderData.held().isEmpty()) {
			// The progress of the phase, with the partial tick. The pull stage of the weapon follows it.
			float time = entity.level().getGameTime() + partialTicks;
			float progress = riderData.phaseLength() <= 0 ? 1.0F
				: Math.max(0.0F, Math.min(1.0F, (time - riderData.phaseStart()) / riderData.phaseLength()));
			ItemStack riderItem = riderData.held().copy();
			String stage = MangudaiTiming.stage(riderData.kind(), riderData.phase(), progress);
			if (stage != null) {
				riderItem.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("wolfarmor", stage));
			}
			ItemStackRenderState riderState = new ItemStackRenderState();
			resolver.updateForLiving(riderState, riderItem, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
			rider = new MangudaiPose(riderData.kind(), riderData.phase(), progress, riderState, riderData.lookYaw(),
					riderData.lookPitch());
		}

		((FabricRenderState) state).setData(WolfExtras.KEY,
			new WolfExtras(hasChest, held, shield, totem, swing[0], swing[1], tool, spear, trident,
				shown.is(ItemTags.AXES) || shown.is(Items.MACE), hung, hung2, entity.isLeftHanded(), slung,
				display.slung().is(Items.CROSSBOW), spear ? WolfPlacement.jab(entity.getSwingAnimation(partialTicks)) : 0.0F, rider, polearm));
	}
}
