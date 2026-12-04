package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import dev.satyrn.wolfarmor.client.renderer.entity.state.WolfExtras;
import dev.satyrn.wolfarmor.world.entity.WolfPlacement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Draws the main hand item of the wolf in its mouth. The item has the head part as its anchor, so it follows the head
 * wherever it looks. The layer is the same as FoxHeldItemLayer of the fox, with the snout of the wolf as the anchor.
 */
public class WolfMouthItemLayer extends RenderLayer<WolfRenderState, WolfModel> {
	private static final float MOUTH_X = WolfPlacement.MOUTH_X;
	private static final float MOUTH_Y = WolfPlacement.MOUTH_Y;
	private static final float TRIDENT_X = WolfPlacement.TRIDENT_X;
	private static final float SPEAR_X = WolfPlacement.SPEAR_X;
	private static final float SPEAR_OUT = WolfPlacement.SPEAR_OUT;
	private static final float TRIDENT_OUT = WolfPlacement.TRIDENT_OUT;
	private static final float SPEAR_CHOKE = WolfPlacement.SPEAR_CHOKE;
	private static final float TRIDENT_CHOKE = WolfPlacement.TRIDENT_CHOKE;
	private static final float TRIDENT_DROP = WolfPlacement.TRIDENT_DROP;
	private static final float SPEAR_ROLL = WolfPlacement.SPEAR_ROLL;
	private static final float AXE_CHOKE = WolfPlacement.AXE_CHOKE;
	private static final float AXE_X = WolfPlacement.AXE_X;
	private static final float AXE_SCALE = WolfPlacement.AXE_SCALE;
	private static final float AXE_Z = WolfPlacement.AXE_Z;
	private static final float GROUND_SHIFT = WolfPlacement.GROUND_SHIFT;
	private static final float MOUTH_Z = WolfPlacement.MOUTH_Z;
	private static final float MOUTH_YAW = WolfPlacement.MOUTH_YAW;
	private static final float FOOD_ROLL = WolfPlacement.FOOD_ROLL;

	private static final float SNOUT_X = WolfPlacement.SNOUT_X;

	/** The sideways offset for the wolf. A left handed wolf gets the mirror about the middle of the snout. */
	private static float mirrorX(final float x, final float side) {
		return side > 0.0F ? x : 2.0F * SNOUT_X - x;
	}

	public WolfMouthItemLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final WolfRenderState state,
		final float yRot,
		final float xRot
	) {
		WolfExtras extras = ((FabricRenderState) state).getData(WolfExtras.KEY);
		if (extras == null) {
			return;
		}
		ItemStackRenderState item = extras.heldItem();
		if (item.isEmpty()) {
			return;
		}

		ModelPart head = this.getParentModel().root().getChild("head");
		poseStack.pushPose();
		poseStack.translate(head.x / 16.0F, head.y / 16.0F, head.z / 16.0F);
		if (state.isBaby) {
			poseStack.scale(0.75F, 0.75F, 0.75F);
		}
		// The head part turns by yaw and pitch. Its child real_head, which holds the snout, turns by the head roll and
		// the body shake inside that, see AdultWolfModel.shakeOffWater. The roll comes last for the same reason.
		poseStack.rotateDegrees(Axis.YP, yRot);
		poseStack.rotateDegrees(Axis.XP, xRot);
		poseStack.rotate(Axis.ZP, state.headRollAngle + state.getBodyRollAngle(0.0F));
		// The poses are for a right handed wolf. A left handed wolf gets the mirror, wherein the x position, the yaw and the roll change sign.
		float side = extras.leftHanded() ? -1.0F : 1.0F;
		if (extras.spear() || extras.trident()) {
			// The pose of ItemInHandLayer for a hand that points forward. The tip points along the head. The wolf holds the haft
			// choked up. The tip stays near the snout and the haft trails back, out to the left of the wolf.
			poseStack.translate(mirrorX(extras.spear() ? SPEAR_X : TRIDENT_X, side),
				extras.spear() ? MOUTH_Y : MOUTH_Y + TRIDENT_DROP, MOUTH_Z);
			poseStack.rotateDegrees(Axis.YP, side * (extras.spear() ? SPEAR_OUT : TRIDENT_OUT));
			poseStack.rotateDegrees(Axis.XP, -90.0F);
			poseStack.rotateDegrees(Axis.YP, 180.0F);
			if (extras.spear()) {
				// Turn the spear about its haft, so the blade lies flat.
				poseStack.rotateDegrees(Axis.YP, side * SPEAR_ROLL);
			}
			// The origin of the model is the grip. A move along the tip direction, negative, slides the haft back.
			// An attack slides the spear forward by the jab, which comes from the swing of the wolf.
			poseStack.translate(0.0F, extras.spear() ? -SPEAR_CHOKE + extras.jab() : -TRIDENT_CHOKE, 0.0F);
			item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
			return;
		}
		// The ground model of an item has a shift of 2 pixels up its sprite. After the turn of 45 degrees, this shift is
		// GROUND_SHIFT blocks along the haft line to the back. A turn of the item by half a turn moves the haft line to the
		// front by the same distance. The turn over of the axe does the same. The z values below put the haft line at the
		// snout in each pose.
		float z;
		if (extras.axe()) {
			z = AXE_Z + GROUND_SHIFT;
		} else {
			z = side > 0.0F ? MOUTH_Z : MOUTH_Z + 2.0F * GROUND_SHIFT;
		}
		poseStack.translate(mirrorX(extras.axe() ? AXE_X : MOUTH_X, side), MOUTH_Y, z);
		if (extras.axe() && side > 0.0F) {
			// The edge of the axe head faces the back of the item. Turn the item over about the line across the mouth, so
			// the edge faces the front of the wolf. The haft and the head side stay where they are.
			poseStack.rotateDegrees(Axis.XP, 180.0F);
		}
		// The item is not mirrored, so the left handed pose is not the negative angle. The 45 degree pose puts the head end
		// of the sprite to the left of the wolf. The turn of 90 degrees more, negative, puts it to the right.
		poseStack.rotateDegrees(Axis.YP, side > 0.0F ? MOUTH_YAW : -(MOUTH_YAW + 90.0F));
		poseStack.rotateDegrees(Axis.XP, 90.0F);
		if (extras.axe()) {
			poseStack.scale(AXE_SCALE, AXE_SCALE, AXE_SCALE);
		} else if (!extras.tool()) {
			// Anything but a tool uses the tool transform, turned 135 degrees in the plane of the item.
			poseStack.rotateDegrees(Axis.ZP, side * FOOD_ROLL);
		}
		item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
