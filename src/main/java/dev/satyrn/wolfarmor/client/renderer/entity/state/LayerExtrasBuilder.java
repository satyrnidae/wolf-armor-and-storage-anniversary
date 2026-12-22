// Builds the extras that the wolf layers draw. The extras are the item models, the totem swing and the Mangudai rider
// pose. The render mixin calls it once for each wolf and frame, so the logic is here and not in the mixin.
package dev.satyrn.wolfarmor.client.renderer.entity.state;

import dev.satyrn.wolfarmor.client.multiplayer.ClientChestStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientMangudaiStore;
import dev.satyrn.wolfarmor.client.multiplayer.ClientWolfDisplay;
import dev.satyrn.wolfarmor.network.MangudaiPayload;
import dev.satyrn.wolfarmor.tags.WolfArmorItemTags;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.PlayerActions;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiTiming;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Gear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class LayerExtrasBuilder {
	private LayerExtrasBuilder() {
	}

	/**
	 * True if the mouth layer holds the item by the handle, like an axe. The items of the tag handle_held_items do. A
	 * tool outside the tag does too, which is the fallback for a tool that a data pack adds to the main hand tag. A sword,
	 * a spear and a trident keep their own pose. An item that is no tool uses the food pose.
	 */
	static boolean usesHandlePose(boolean handleTag, boolean tool, boolean sword, boolean spear, boolean trident) {
		return handleTag || tool && !sword && !spear && !trident;
	}

	public static LayerExtras build(final Wolf entity, final float partialTicks) {
		boolean hasChest = ClientChestStore.has(entity.getId());

		var resolver = Minecraft.getInstance().getItemModelResolver();
		ItemStackRenderState held = new ItemStackRenderState();
		// While the wolf eats, the server swaps the food into the main hand, so this shows the food too. The layers draw a
		// shield or a totem in the main hand on the back or at the collar, as in the off hand.
		ItemStack mainHand = entity.getMainHandItem();
		// The server found the bow, the side tools and the charm in all slots of the wolf, the chest too.
		DisplayItems display = ClientWolfDisplay.get(entity.getId());
		// An item of the side mount tag that the main hand refuses hangs from the side of the mane. If a data pack puts
		// it in the main hand tag, the wolf holds it in the mouth.
		boolean hangs = DisplayItems.sideMounted(mainHand.is(WolfArmorItemTags.ON_BACK_HUNG_FROM_SIDE),
			mainHand.is(WolfArmorItemTags.MAIN_HAND), false);
		// A bow, a crossbow and a Mangudai spear or trident lie on the back, so the mouth shows none of them.
		ItemStack shown = Gear.isBackItem(mainHand) || hangs || DisplayItems.mainHandOnBack(mainHand, entity.level())
			? ItemStack.EMPTY : mainHand;
		ItemStackRenderState slung = new ItemStackRenderState();
		// A spear or a trident on the back uses the long held model.
		Gear.Back slungBack = Gear.back(display.slung());
		boolean polearm = slungBack == Gear.Back.POLEARM;
		resolver.updateForLiving(slung, display.slung(),
			polearm ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.GROUND, entity);
		ItemStackRenderState hung = new ItemStackRenderState();
		resolver.updateForLiving(hung, display.side1(), ItemDisplayContext.GROUND, entity);
		ItemStackRenderState hung2 = new ItemStackRenderState();
		resolver.updateForLiving(hung2, display.side2(), ItemDisplayContext.GROUND, entity);
		Gear.Held shownHeld = Gear.held(shown);
		boolean trident = shownHeld == Gear.Held.TRIDENT;
		boolean spear = shownHeld == Gear.Held.SPEAR;
		// A spear or a trident uses the model of the player hand, which has the pose that points the tip forward.
		resolver.updateForLiving(held, shown,
			spear || trident ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.GROUND, entity);
		boolean tool = shown.has(DataComponents.TOOL) || shown.has(DataComponents.WEAPON);
		boolean axePose = usesHandlePose(shown.is(WolfArmorItemTags.HELD_BY_HANDLE), tool, shownHeld == Gear.Held.SWORD, spear,
			trident);

		ItemStackRenderState shield = new ItemStackRenderState();
		EquipmentSlot shieldSlot = Gear.shieldSlot(entity);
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

		return new LayerExtras(hasChest, held, shield, totem, swing[0], swing[1], tool, spear, trident,
				axePose, hung, hung2, entity.isLeftHanded(), slung, slungBack,
			spear ? ItemPlacement.jab(entity.getSwingAnimation(partialTicks)) : 0.0F, rider,
			hasChest && ClientChestStore.isEnder(entity.getId()), display.quiver(),
			QuiverArrows.shaftTexture(display.ammo()), QuiverArrows.tipTexture(display.ammo()),
			QuiverArrows.tipColor(display.ammo()));
	}
}
