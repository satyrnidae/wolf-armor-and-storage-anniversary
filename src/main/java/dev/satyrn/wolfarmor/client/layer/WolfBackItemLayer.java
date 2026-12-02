// Draws the off hand item of the wolf. A shield leans on the back, with its top end on the mane. A totem hangs from the
// collar, on the front of the mane. A pickaxe, a shovel or a hoe hangs from the side of the mane. Each item is anchored to a body part, so it follows the wolf in every pose, also when
// the wolf sits.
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
import net.minecraft.util.Mth;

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
	// A bow or a crossbow on the back. The body box spans y -2..7 and z -3..3, and the mane in front of it is 1 pixel higher.
	// Tune these by eye. The bow is slung across the back: the chord runs from the left shoulder to the base of the tail, 20
	// degrees from the spine, with the belly to the right of the wolf. The bow sprite has its chord along its diagonal and its
	// belly to the upper left, so it turns 45 degrees for the spine and 20 degrees more. SLUNG_X is to the left of the wolf.
	private static final float SLUNG_X = 0.15F;
	// The bow overlaps the mane, which is in front of the body (y below -2) and 1 pixel higher, so z is higher too.
	private static final float SLUNG_Y = -1.0F / 16.0F;
	private static final float SLUNG_Z = 4.8F / 16.0F;
	private static final float SLUNG_PITCH = 6.0F;
	private static final float BOW_TURN = 65.0F;
	// The crossbow lies in the middle of the back. The arc of the prod, at the front end of the sprite, faces the back of the
	// wolf, and the stock angles up across the back to the left shoulder. The stock is 55 degrees from the spine. The turn
	// is 45 degrees for the spine, 55 degrees more and half a turn to put the front end of the sprite to the back.
	private static final float CROSSBOW_TURN = 280.0F;
	// Negative x is to the right of the wolf.
	private static final float CROSSBOW_X = -0.1F;
	private static final float CROSSBOW_Y = 0.5F / 16.0F;
	private static final float CROSSBOW_Z = 4.2F / 16.0F;
	private static final float SLUNG_SCALE = 1.3F;
	private static final float TOTEM_X = 1.0F / 16.0F;
	private static final float TOTEM_Y = -2.5F / 16.0F;
	private static final float TOTEM_PIVOT_Z = -2.5F / 16.0F;
	// Distance from the pivot to the middle of the totem item. It matches the pendulum length of TotemSwing.
	private static final float TOTEM_HANG = 2.5F / 16.0F;
	// The totem is a charm, about half of the size of the ground item.
	private static final float TOTEM_SCALE = 0.5F;
	// A tool that hangs from the side of the mane. The mane is about 0.19 blocks from its middle to its side. Tune by eye.
	// x is the distance from the middle of the wolf to the pivot.
	// The mane is 8 pixels wide, so its side is 0.25 blocks from the middle. The pivot is just outside of it.
	private static final float HUNG_X = 0.29F;
	// y is down. The pivot is above the middle of the mane, near its top.
	private static final float HUNG_Y = -0.12F;
	// Distance from the pivot to the middle of the tool.
	private static final float HUNG_HANG = 0.3F;
	private static final float HUNG_SCALE = 1.2F;
	// Sideways distance in sprite pixels from the middle of the sprite to the line of the handle.
	private static final float HANDLE_OFFSET_PIXELS = 0.71F;
	// The swing at full walk speed, in radians. The phase is the leg phase of the wolf, and the tool lags it.
	private static final float HUNG_PITCH = 0.3F;
	private static final float HUNG_ROLL = 0.15F;
	private static final float HUNG_LAG = 0.6F;
	private static final float LEG_FREQUENCY = 0.6662F;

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
		if (!extras.slung().isEmpty()) {
			poseStack.pushPose();
			this.getParentModel().root().getChild("body").translateAndRotate(poseStack);
			// The weapon lies on the back. In this frame x is to the side, y points to the tail and z up. The front end is
			// raised, so it clears the mane, which is higher than the body.
			if (extras.crossbow()) {
				poseStack.translate(CROSSBOW_X, CROSSBOW_Y, CROSSBOW_Z);
			} else {
				poseStack.translate(SLUNG_X, SLUNG_Y, SLUNG_Z);
			}
			poseStack.rotateDegrees(Axis.XP, -SLUNG_PITCH);
			poseStack.rotateDegrees(Axis.ZP, extras.crossbow() ? CROSSBOW_TURN : BOW_TURN);
			poseStack.scale(SLUNG_SCALE, SLUNG_SCALE, SLUNG_SCALE);
			extras.slung().submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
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
		// The first tool hangs on the side of the hand of the wolf: the right side of a right handed wolf, the left side of a
		// left handed one. The second tool hangs on the other side.
		this.drawHung(poseStack, submitNodeCollector, lightCoords, state, extras.hung(), extras.leftHanded() ? 1.0F : -1.0F);
		this.drawHung(poseStack, submitNodeCollector, lightCoords, state, extras.hung2(), extras.leftHanded() ? -1.0F : 1.0F);
	}

	/** A tool that hangs from the mane. The side is 1 for the left of the wolf and -1 for the right. */
	private void drawHung(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
		WolfRenderState state, ItemStackRenderState item, float side) {
		if (!item.isEmpty()) {
			float phase = state.walkAnimationPos * LEG_FREQUENCY - HUNG_LAG;
			float speed = state.walkAnimationSpeed;
			poseStack.pushPose();
			// Only the position of the mane is used, not its turn. The tool hangs straight down by gravity, also when the
			// wolf sits and the mane tilts. This is how the chest packs work. The frame is the model frame: x is to the
			// left of the wolf, y is down and z is to the back.
			ModelPart mane = this.getParentModel().root().getChild("upper_body");
			poseStack.translate(side * HUNG_X, mane.y / 16.0F + HUNG_Y, mane.z / 16.0F);
			// The pivot is on the mane. The tool swings about it with the walk, back and forth and a little in and out.
			poseStack.rotate(Axis.XP, Mth.sin(phase) * speed * HUNG_PITCH);
			poseStack.rotate(Axis.ZP, Mth.cos(phase) * speed * HUNG_ROLL * side);
			poseStack.translate(0.0F, HUNG_HANG, 0.0F);
			// Calls apply last to first: the head of the tool turns up and the handle down, the item turns over so the
			// top goes up in the model frame, then the face turns to the side.
			// Both wolves use the same turn, so the head of a hoe points to the back on both. On the left side the face of the
			// item then looks to the inside, which is not visible for a flat item.
			poseStack.rotateDegrees(Axis.YP, -90.0F);
			// Center the brown handle on the pivot. A hoe is not symmetrical, so the head does not give the middle. The
			// handle line of every tool sprite is 0.71 pixels off the middle of the sprite. The ground model is half size.
			// The shift changes sign on the left side, where the item turns the other way about the pivot.
			poseStack.translate(-side * HANDLE_OFFSET_PIXELS * 0.5F * HUNG_SCALE / 16.0F, 0.0F, 0.0F);
			poseStack.rotateDegrees(Axis.ZP, 180.0F);
			poseStack.rotateDegrees(Axis.ZP, 45.0F);
			poseStack.scale(HUNG_SCALE, HUNG_SCALE, HUNG_SCALE);
			item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}
}
