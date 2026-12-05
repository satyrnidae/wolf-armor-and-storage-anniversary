// The render layer that draws the chest on the flanks of a wolf.
package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.satyrn.wolfarmor.client.model.WolfChestModel;
import dev.satyrn.wolfarmor.client.renderer.entity.state.WolfExtras;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;

/** Draws the chest on the flanks of the wolf. It draws for adult wolves only, because the pack has no pup size. */
public class WolfChestLayer extends RenderLayer<WolfRenderState, WolfModel> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/chest.png");

	private static final Identifier ENDER_TEXTURE =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/ender_chest.png");

	private final WolfChestModel model = new WolfChestModel(WolfChestModel.createLayer().bakeRoot());

	public WolfChestLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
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
		if (extras == null || !extras.hasChest() || state.isBaby) {
			return;
		}
		this.model.setupAnim(state);
		coloredCutoutModelCopyLayerRender(this.model, extras.enderChest() ? ENDER_TEXTURE : TEXTURE, poseStack, submitNodeCollector, lightCoords, state, -1, 1);
	}
}
