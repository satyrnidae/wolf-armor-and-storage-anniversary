// Draws the off hand item of the wolf. A shield leans on the back, with its top end on the mane. A totem hangs from the
// collar, on the front of the mane. A pickaxe, a shovel or a hoe hangs from the side of the mane. Each item has a body
// part as its anchor, so it follows the wolf in every pose, including when the wolf sits.
package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import dev.satyrn.wolfarmor.client.renderer.entity.state.WolfExtras;
import dev.satyrn.wolfarmor.world.entity.WolfPlacement;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGear;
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
import net.minecraft.util.Mth;

public class WolfBackItemLayer extends RenderLayer<WolfRenderState, WolfModel> {
	private static final float SHIELD_Y = WolfPlacement.SHIELD_Y;
	private static final float SHIELD_Z = WolfPlacement.SHIELD_Z;
	private static final float SHIELD_SCALE = WolfPlacement.SHIELD_SCALE;
	private static final float SHIELD_TILT = WolfPlacement.SHIELD_TILT;
	private static final float SLUNG_X = WolfPlacement.SLUNG_X;
	private static final float SLUNG_Y = WolfPlacement.SLUNG_Y;
	private static final float SLUNG_Z = WolfPlacement.SLUNG_Z;
	private static final float SLUNG_PITCH = WolfPlacement.SLUNG_PITCH;
	private static final float BOW_TURN = WolfPlacement.BOW_TURN;
	private static final float CROSSBOW_TURN = WolfPlacement.CROSSBOW_TURN;
	private static final float CROSSBOW_X = WolfPlacement.CROSSBOW_X;
	private static final float CROSSBOW_Y = WolfPlacement.CROSSBOW_Y;
	private static final float CROSSBOW_Z = WolfPlacement.CROSSBOW_Z;
	private static final float SLUNG_SCALE = WolfPlacement.SLUNG_SCALE;
	private static final float TOTEM_X = WolfPlacement.TOTEM_X;
	private static final float TOTEM_Y = WolfPlacement.TOTEM_Y;
	private static final float TOTEM_PIVOT_Z = WolfPlacement.TOTEM_PIVOT_Z;
	private static final float TOTEM_HANG = WolfPlacement.TOTEM_HANG;
	private static final float TOTEM_SCALE = WolfPlacement.TOTEM_SCALE;
	private static final float HUNG_X = WolfPlacement.HUNG_X;
	private static final float HUNG_Y = WolfPlacement.HUNG_Y;
	private static final float HUNG_HANG = WolfPlacement.HUNG_HANG;
	private static final float HUNG_SCALE = WolfPlacement.HUNG_SCALE;
	private static final float HANDLE_OFFSET_PIXELS = WolfPlacement.HANDLE_OFFSET_PIXELS;
	private static final float HUNG_PITCH = WolfPlacement.HUNG_PITCH;
	private static final float HUNG_ROLL = WolfPlacement.HUNG_ROLL;
	private static final float HUNG_LAG = WolfPlacement.HUNG_LAG;
	private static final float LEG_FREQUENCY = WolfPlacement.LEG_FREQUENCY;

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
			// Calls apply last to first. The item turns about z to put its top to the mane, then it tilts about x.
			poseStack.rotateDegrees(Axis.XP, -SHIELD_TILT);
			poseStack.rotateDegrees(Axis.ZP, 180.0F);
			poseStack.scale(SHIELD_SCALE, SHIELD_SCALE, SHIELD_SCALE);
			extras.shield().submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		if (!extras.slung().isEmpty()) {
			poseStack.pushPose();
			this.getParentModel().root().getChild("body").translateAndRotate(poseStack);
			// The weapon lies on the back. In this frame x is to the side, y points to the tail and z up. The front end rises,
			// so it clears the mane, which is higher than the body.
			if (extras.slungBack() == WolfGear.Back.POLEARM) {
				// A spear or a trident uses the long held model. It lies along the spine, turned a little from it.
				poseStack.translate(WolfPlacement.POLEARM_X, WolfPlacement.POLEARM_Y, WolfPlacement.POLEARM_Z);
				poseStack.rotateDegrees(Axis.XP, -SLUNG_PITCH);
				poseStack.rotateDegrees(Axis.ZP, WolfPlacement.POLEARM_TURN);
				poseStack.scale(WolfPlacement.POLEARM_SCALE, WolfPlacement.POLEARM_SCALE, WolfPlacement.POLEARM_SCALE);
				poseStack.rotateDegrees(Axis.YP, WolfPlacement.POLEARM_ROLL);
			} else {
				boolean angleOffset = extras.slungBack() == WolfGear.Back.ANGLE_OFFSET;
				if (angleOffset) {
					poseStack.translate(CROSSBOW_X, CROSSBOW_Y, CROSSBOW_Z);
				} else {
					poseStack.translate(SLUNG_X, SLUNG_Y, SLUNG_Z);
				}
				poseStack.rotateDegrees(Axis.XP, -SLUNG_PITCH);
				poseStack.rotateDegrees(Axis.ZP, angleOffset ? CROSSBOW_TURN : BOW_TURN);
				poseStack.scale(SLUNG_SCALE, SLUNG_SCALE, SLUNG_SCALE);
			}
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
		// The first tool hangs on the side of the hand of the wolf. That is the right side of a right handed wolf and the
		// left side of a left handed one. The second tool hangs on the other side.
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
			// The code uses only the position of the mane, not its turn. The tool hangs straight down by gravity, also when the
			// wolf sits and the mane tilts. This is how the chest packs work. The frame is the model frame. In it, x is to the
			// left of the wolf, y is down and z is to the back.
			ModelPart mane = this.getParentModel().root().getChild("upper_body");
			poseStack.translate(side * HUNG_X, mane.y / 16.0F + HUNG_Y, mane.z / 16.0F);
			// The pivot is on the mane. The tool swings about it with the walk, back and forth and a little in and out.
			poseStack.rotate(Axis.XP, Mth.sin(phase) * speed * HUNG_PITCH);
			poseStack.rotate(Axis.ZP, Mth.cos(phase) * speed * HUNG_ROLL * side);
			poseStack.translate(0.0F, HUNG_HANG, 0.0F);
			// Calls apply last to first. The head of the tool turns up and the handle down. The item turns over so that the top
			// goes up in the model frame. Then the face turns to the side. Both wolves use the same turn, so the head of a hoe
			// points to the back on both. On the left side the face of the item then looks to the inside, which is not visible
			// for a flat item.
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
