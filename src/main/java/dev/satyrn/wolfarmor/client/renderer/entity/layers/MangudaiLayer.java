// Draws the Mangudai rider on the back of the wolf, and the weapon in its hands. The mob depends on the weapon. The
// rider is a model, not an entity. The pose comes from the render state, which gets it from the payload of the server.
package dev.satyrn.wolfarmor.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.satyrn.wolfarmor.client.model.MangudaiRiderModel;
import dev.satyrn.wolfarmor.client.renderer.entity.state.LayerExtras;
import dev.satyrn.wolfarmor.client.renderer.entity.state.MangudaiPose;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class MangudaiLayer extends RenderLayer<WolfRenderState, WolfModel> {
	/** The textures of the riders: the baby skeleton, the baby pillager and the baby drowned with its outer layer. */
	private static final Identifier SKELETON =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/mangudai/skeleton_baby.png");
	private static final Identifier PILLAGER =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/mangudai/pillager_baby.png");
	private static final Identifier GOBLIN =
		Identifier.fromNamespaceAndPath("wolfarmor", "textures/entity/wolf/mangudai/goblin.png");
	private static final Identifier DROWNED = Identifier.withDefaultNamespace("textures/entity/zombie/drowned_baby.png");
	private static final Identifier DROWNED_OUTER =
		Identifier.withDefaultNamespace("textures/entity/zombie/drowned_outer_layer_baby.png");

	/** The idle trident moves this many pixels along the arm, to the hand. Raise it if the hand is still too high. */
	private static final float IDLE_TRIDENT_SHIFT = 3.0F;

	/** The idle spear moves this many pixels along the arm, to the hand. The spear is longer than the trident. */
	private static final float IDLE_SPEAR_SHIFT = 3.3F;

	private final MangudaiRiderModel skeleton = bake(MangudaiKind.BOW, false);
	private final MangudaiRiderModel pillager = bake(MangudaiKind.CROSSBOW, false);
	private final MangudaiRiderModel goblin = bake(MangudaiKind.SPEAR, false);
	private final MangudaiRiderModel drowned = bake(MangudaiKind.TRIDENT, false);
	private final MangudaiRiderModel drownedOuter = bake(MangudaiKind.TRIDENT, true);

	public MangudaiLayer(final RenderLayerParent<WolfRenderState, WolfModel> renderer) {
		super(renderer);
	}

	private static MangudaiRiderModel bake(final MangudaiKind kind, final boolean outer) {
		return new MangudaiRiderModel(MangudaiRiderModel.createLayer(kind, outer).bakeRoot());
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
		MangudaiPose pose = extras == null ? null : extras.mangudai();
		if (pose == null || state.isBaby || state.isInvisible) {
			return;
		}
		MangudaiRiderModel model = switch (pose.kind()) {
			case CROSSBOW -> this.pillager;
			case TRIDENT -> this.drowned;
			case SPEAR -> this.goblin;
			default -> this.skeleton;
		};
		Identifier texture = switch (pose.kind()) {
			case CROSSBOW -> PILLAGER;
			case TRIDENT -> DROWNED;
			case SPEAR -> GOBLIN;
			default -> SKELETON;
		};
		model.setupAnim(state);
		// The rider is a spirit of the enchantment, so it has the glint of an enchanted item.
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		submitNodeCollector.order(1).submitModel(model, state, poseStack, RenderTypes.armorCutoutNoCullGlint(texture),
			lightCoords, overlay, -1, null, state.outlineColor);
		if (pose.kind() == MangudaiKind.TRIDENT) {
			// The outer layer of the baby drowned.
			this.drownedOuter.setupAnim(state);
			submitNodeCollector.order(2).submitModel(this.drownedOuter, state, poseStack,
				RenderTypes.armorCutoutNoCullGlint(DROWNED_OUTER), lightCoords, overlay, -1, null, state.outlineColor);
		}
		if (pose.held().isEmpty()) {
			return;
		}
		poseStack.pushPose();
		// The weapon is in the right hand of the rider. It follows the arm, as the item of a vanilla mob does. Move to the
		// hand, then turn the item to point along the arm.
		model.translateToHand(poseStack);
		if (pose.kind() == MangudaiKind.SPEAR && pose.phase() != MangudaiState.Phase.WAIT) {
			// In the charge and the thrust the arms are out to the front and the spear points the same way, along the arm.
			// The turn is in the frame of the arm, before the turn of the item. Change its sign if the tip points back.
			poseStack.rotateDegrees(Axis.XP, 90.0F);
		}
		poseStack.rotateDegrees(Axis.XP, -90.0F);
		poseStack.rotateDegrees(Axis.YP, 180.0F);
		// The arm of the rider is 1 pixel wide and 5 long, and a Pillager arm is 4 wide and 12 long. The hand is at the end
		// of the arm, so the item is 4 pixels along the arm, in the middle.
		poseStack.translate(0.0F, 1.0F / 16.0F, -4.0F / 16.0F);
		if (pose.kind() == MangudaiKind.TRIDENT && pose.phase() != MangudaiState.Phase.DRAW) {
			// The idle trident is not turned, so its shaft runs up the arm. The hand moves up the shaft to the grip.
			poseStack.translate(0.0F, 0.0F, -IDLE_TRIDENT_SHIFT / 16.0F);
		}
		if (pose.kind() == MangudaiKind.SPEAR && pose.phase() == MangudaiState.Phase.WAIT) {
			// The idle spear stands up. The hand moves down the shaft, so the grip is in the hand.
			poseStack.translate(0.0F, 0.0F, -IDLE_SPEAR_SHIFT / 16.0F);
		}
		if (pose.kind() == MangudaiKind.TRIDENT && pose.phase() == MangudaiState.Phase.DRAW) {
			// The arm goes up over the head in the raise. The trident turns end for end about the hand at once, so the
			// prongs aim forward and not back.
			poseStack.rotateDegrees(Axis.XP, 180.0F);
		}
		if (pose.kind() == MangudaiKind.SPEAR && pose.phase() == MangudaiState.Phase.HOLD) {
			// In the thrust the spear slides out along its length, as in the bite of the wolf with a spear in its mouth.
			poseStack.translate(0.0F, ItemPlacement.jab(pose.progress()), 0.0F);
		}
		pose.held().submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
