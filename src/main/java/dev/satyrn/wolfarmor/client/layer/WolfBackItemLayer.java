// Draws the off hand item of the wolf. A shield leans on the back, with its top end on the mane. A totem hangs from the
// collar, on the front of the mane. Each item is anchored to a body part, so it follows the wolf in every pose, also when
// the wolf sits.
package dev.satyrn.wolfarmor.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.satyrn.wolfarmor.client.WolfExtras;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class WolfBackItemLayer extends RenderLayer<WolfRenderState, WolfModel> {
	// Both body parts have a 90 degree turn about x. In their local frame x is to the side, y points to the tail and z
	// points up, in model pixels. The body box spans y -2..7 and z -3..3. The mane box spans y -3..3 and z -3..4, and its
	// middle is 1 pixel to the side. Tune these by eye.
	private static final float SHIELD_Y = 6.2F / 16.0F;
	private static final float SHIELD_Z = 3.1F / 16.0F;
	// The item model of a shield in the ground context is half of the size of the shield in a hand. Twice is the size of
	// the shield of a player. This is larger, so the shield covers the whole back.
	private static final float SHIELD_SCALE = 2.7F;
	// Tilt of the shield in degrees. The top end of the shield is raised to the mane.
	private static final float SHIELD_TILT = 6.0F;
	private static final float TOTEM_X = 1.0F / 16.0F;
	private static final float TOTEM_Y = -2.5F / 16.0F;
	private static final float TOTEM_PIVOT_Z = -2.5F / 16.0F;
	// Distance from the pivot to the middle of the totem item. It matches the pendulum length of TotemSwing.
	private static final float TOTEM_HANG = 2.5F / 16.0F;
	// The totem is a charm, about half of the size of the ground item.
	private static final float TOTEM_SCALE = 0.5F;

	public WolfBackItemLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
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
		if (extras == null || state.isBaby) {
			return;
		}
		if (!extras.shield().isEmpty()) {
			poseStack.pushPose();
			this.getParentModel().root().getChild("body").translateAndRotate(poseStack);
			poseStack.translate(0.0F, SHIELD_Y, SHIELD_Z);
			// Calls apply last to first: the item turns about z to put its top to the mane, then it tilts about x.
			poseStack.rotateDegrees(Axis.XP, -SHIELD_TILT);
			poseStack.rotateDegrees(Axis.ZP, 180.0F);
			poseStack.scale(SHIELD_SCALE, SHIELD_SCALE, SHIELD_SCALE);
			extras.shield().submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		if (!extras.totem().isEmpty()) {
			poseStack.pushPose();
			this.getParentModel().root().getChild("upper_body").translateAndRotate(poseStack);
			// The pivot is the collar. The totem swings about it, then hangs down its length, with its face to the front.
			poseStack.translate(TOTEM_X, TOTEM_Y, TOTEM_PIVOT_Z);
			poseStack.rotate(Axis.XP, -extras.swingPitch());
			poseStack.rotate(Axis.YP, -extras.swingRoll());
			poseStack.translate(0.0F, 0.0F, -TOTEM_HANG);
			poseStack.rotateDegrees(Axis.XP, 90.0F);
			poseStack.scale(TOTEM_SCALE, TOTEM_SCALE, TOTEM_SCALE);
			extras.totem().submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}
}
