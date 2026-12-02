package dev.satyrn.wolfarmor.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.satyrn.wolfarmor.client.WolfExtras;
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
 * Draws the wolf's main hand item in its mouth, anchored to the head part so it follows the head wherever it looks. Same
 * layer as the fox's FoxHeldItemLayer, with the wolf's snout for an anchor.
 */
public class WolfMouthItemLayer extends RenderLayer<WolfRenderState, WolfModel> {
	// Offsets from the head part's pivot, in blocks. The wolf's snout box runs x -0.5..2.5, y 0..3, z -5..-1 in model pixels,
	// so the tip is about -0.31 forward and the item sits a little past it. y is down. Tune these by eye.
	// x is the wolf's left, it's shifted that way so the mouth closes on the blade end instead of the middle of the sword.
	private static final float MOUTH_X = 0.0625F + 0.1F + (float) (Math.sqrt(2.0) / 2.0 / 16.0);
	private static final float MOUTH_Y = 0.15F;
	// z is forward, along the wolf's spine.
	private static final float MOUTH_Z = -0.4F;
	// Turn about the head's up axis, positive is clockwise seen from above.
	private static final float MOUTH_YAW = 45.0F;
	// Extra turn of an item that is not a tool, in degrees, about the axis that points out of the face of the item.
	private static final float FOOD_ROLL = 135.0F;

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
		poseStack.translate(MOUTH_X, MOUTH_Y, MOUTH_Z);
		poseStack.rotateDegrees(Axis.YP, MOUTH_YAW);
		poseStack.rotateDegrees(Axis.XP, 90.0F);
		if (!extras.tool()) {
			// Anything but a tool uses the tool transform, turned 135 degrees in the plane of the item.
			poseStack.rotateDegrees(Axis.ZP, FOOD_ROLL);
		}
		item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
