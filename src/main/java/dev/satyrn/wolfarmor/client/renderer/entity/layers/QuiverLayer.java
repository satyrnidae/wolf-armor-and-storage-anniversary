// The render layer that draws the quiver on the back of a wolf. The server sends the state of the quiver. The layer
// follows the body of the wolf, so the quiver stays on the back when the wolf sits.
package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.satyrn.wolfarmor.client.model.QuiverModel;
import dev.satyrn.wolfarmor.client.renderer.entity.state.LayerExtras;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;

/** Draws the quiver on the back of an adult wolf. A client without the mod sees no quiver. */
public class QuiverLayer extends RenderLayer<WolfRenderState, WolfModel> {
	private static final Identifier QUIVER_TEXTURE =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/quiver.png");

	private final QuiverModel quiver = new QuiverModel(QuiverModel.createLayer().bakeRoot(), QuiverModel.Pass.QUIVER);
	private final QuiverModel allArrows = new QuiverModel(QuiverModel.createLayer().bakeRoot(), QuiverModel.Pass.ARROWS);
	private final QuiverModel shafts = new QuiverModel(QuiverModel.createLayer().bakeRoot(), QuiverModel.Pass.SHAFTS);
	private final QuiverModel tips = new QuiverModel(QuiverModel.createLayer().bakeRoot(), QuiverModel.Pass.TIPS);

	public QuiverLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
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
		LayerExtras extras = ((FabricRenderState) state).getData(LayerExtras.KEY);
		if (extras == null || extras.quiver() < 0 || state.isBaby) {
			return;
		}
		poseStack.pushPose();
		// The model of the quiver has the frame of the wolf model, so the pose goes to the body and then back to the frame
		// of the wolf model. The body has its standing pose there. A sitting wolf moves the body and the quiver follows.
		this.getParentModel().root().getChild("body").translateAndRotate(poseStack);
		poseStack.rotateDegrees(Axis.XP, -90.0F);
		poseStack.translate(0.0F, -ItemPlacement.STAND_Y / 16.0F, -ItemPlacement.STAND_Z / 16.0F);
		this.quiver.setupAnim(state);
		coloredCutoutModelCopyLayerRender(this.quiver, QUIVER_TEXTURE, poseStack, submitNodeCollector, lightCoords, state, -1, 1);
		if (extras.quiver() > 0) {
			if (extras.tipColor() == -1 && extras.tipTexture().equals(extras.arrowTexture())) {
				// No tint and one texture, so 1 pass draws the whole arrow.
				this.allArrows.setupAnim(state);
				coloredCutoutModelCopyLayerRender(this.allArrows, extras.arrowTexture(), poseStack, submitNodeCollector,
					lightCoords, state, -1, 2);
			} else {
				// The shafts never take the tint. Only the heads of a tipped arrow take the potion color.
				this.shafts.setupAnim(state);
				coloredCutoutModelCopyLayerRender(this.shafts, extras.arrowTexture(), poseStack, submitNodeCollector,
					lightCoords, state, -1, 2);
				this.tips.setupAnim(state);
				coloredCutoutModelCopyLayerRender(this.tips, extras.tipTexture(), poseStack, submitNodeCollector, lightCoords,
					state, extras.tipColor(), 3);
			}
		}
		poseStack.popPose();
	}
}
