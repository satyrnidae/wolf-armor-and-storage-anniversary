// The render layer that draws the chest on the flanks of a wolf.
package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.satyrn.wolfarmor.client.model.WolfChestModel;
import dev.satyrn.wolfarmor.client.renderer.entity.state.LayerExtras;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;

/** Draws the chest on the flanks of the wolf. It draws for adult wolves only, because the pack has no pup size. */
public class ChestLayer extends RenderLayer<WolfRenderState, WolfModel> {
	private static Identifier texture(ChestVariant chestVariant, CopperWeatheringStage weathering) {
		return Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/" + ChestTextureLookup.texture(chestVariant, weathering) + ".png");
	}

	private final WolfChestModel model = new WolfChestModel(WolfChestModel.createLayer().bakeRoot());

	public ChestLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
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
		if (extras == null || !extras.hasChest() || state.isBaby) {
			return;
		}
		this.model.setupAnim(state);
		coloredCutoutModelCopyLayerRender(this.model, texture(extras.chestVariant(), extras.chestWeathering()), poseStack, submitNodeCollector, lightCoords, state, -1, 1);
	}
}
