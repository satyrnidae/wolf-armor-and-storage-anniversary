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
	// A spear is held at the middle of the snout, along the head.
	private static final float TRIDENT_X = 0.0625F;
	// The spear is held on the left side of the mouth. x is the left of the wolf.
	private static final float SPEAR_X = 0.17F;
	// Angle in degrees that swings the haft out to the left of the wolf. The tip turns to the middle.
	// It must clear the head, the body and the chest packs, which reach 0.375 blocks to each side.
	// The spear is 15 degrees counterclockwise seen from above, from the earlier angle of 55 degrees.
	private static final float SPEAR_OUT = 40.0F;
	// The trident has its own angle, the first one tried. With the grip low on the haft, it no longer goes through the wolf.
	private static final float TRIDENT_OUT = 25.0F;
	// Distance in blocks that the haft slides back along its length. Tune these by eye.
	// The grip is 8 pixels (0.5 block) further down the haft than in the first try, so the choke is 0.5 smaller.
	private static final float SPEAR_CHOKE = 0.3F;
	// Negative, so the trident slides forward and sticks out further.
	private static final float TRIDENT_CHOKE = -0.15F;
	// The trident is held lower than the spear, in blocks. y is down.
	private static final float TRIDENT_DROP = 0.1F;
	// Turn of the spear about its haft in degrees.
	private static final float SPEAR_ROLL = 90.0F;
	// An axe is held at the middle of the haft, and it is larger than the ground item. Tune these by eye.
	// The middle of the haft is about 0.115 blocks from the middle of the sprite, to the right of the wolf. The item moves
	// to the left by that much, so the snout closes on the middle of the haft.
	// The wolf chokes up on the axe: the grip moves toward the head by AXE_CHOKE blocks, so the item moves back from the head.
	private static final float AXE_CHOKE = 0.1F;
	private static final float AXE_X = 0.0625F + 0.115F - AXE_CHOKE;
	private static final float AXE_SCALE = 1.3F;
	// The haft of the axe is held in the middle of the snout, which runs z -0.31..-0.06.
	private static final float AXE_Z = -0.2F;
	// Shift of the haft line to the back in the right handed pose of a sword, from the ground model of the item.
	private static final float GROUND_SHIFT = 0.088F;
	// z is forward, along the wolf's spine.
	private static final float MOUTH_Z = -0.4F;
	// Turn about the head's up axis, positive is clockwise seen from above.
	private static final float MOUTH_YAW = 45.0F;
	// Extra turn of an item that is not a tool, in degrees, about the axis that points out of the face of the item.
	private static final float FOOD_ROLL = 135.0F;

	// The snout is not centered on the head part. Its box runs x -0.5..2.5 pixels, so the middle is at 1 pixel.
	private static final float SNOUT_X = 1.0F / 16.0F;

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
		// The poses are for a right handed wolf. A left handed wolf gets the mirror: x, yaw and roll change sign.
		float side = extras.leftHanded() ? -1.0F : 1.0F;
		if (extras.spear() || extras.trident()) {
			// The pose of ItemInHandLayer for a hand that points forward: the tip points along the head. The wolf holds the
			// haft choked up, so the tip stays near the snout and the haft trails back, out to the left of the wolf.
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
			poseStack.translate(0.0F, extras.spear() ? -SPEAR_CHOKE : -TRIDENT_CHOKE, 0.0F);
			item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
			return;
		}
		// The ground model of an item is moved up its sprite by 2 pixels, which is GROUND_SHIFT blocks along the haft line to
		// the back, after the turn of 45 degrees. A turn of the item by half a turn, or the turn over of the axe, moves the haft
		// line to the front by the same distance. The z values below put the haft line at the snout in each pose.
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
