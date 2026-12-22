// The Mangudai rider is a baby mob in a sitting pose on the back of the wolf. Each weapon has its own mob. A bow has a
// baby skeleton, a crossbow has a baby pillager and a trident has a baby drowned. The boxes come from RiderBoxes. The
// rider turns with its look. The legs hang over the sides and do not move. The arms take the bow pose, the crossbow
// poses (load, hold) or the raised trident pose of the vanilla mobs.
package dev.satyrn.wolfarmor.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.satyrn.wolfarmor.client.renderer.entity.state.LayerExtras;
import dev.satyrn.wolfarmor.client.renderer.entity.state.MangudaiPose;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
import dev.satyrn.wolfarmor.world.entity.RiderBoxes;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiState;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.util.Mth;

public class MangudaiRiderModel extends EntityModel<WolfRenderState> {
	private static final float DEGREES = (float) (Math.PI / 180.0D);

	private final ModelPart seat;
	private final ModelPart head;
	private final java.util.List<ModelPart> headParts = new java.util.ArrayList<>();
	private final ModelPart leftArm;
	private final ModelPart rightArm;

	public MangudaiRiderModel(final ModelPart root) {
		super(root);
		this.seat = root.getChild("seat");
		this.head = this.seat.getChild("head");
		for (String name : RiderBoxes.HEAD_PARTS) {
			if (this.seat.hasChild(name)) {
				this.headParts.add(this.seat.getChild(name));
			}
		}
		this.leftArm = this.seat.getChild("left_arm");
		this.rightArm = this.seat.getChild("right_arm");
	}

	/** The layer of the rider of a kind, or of its outer layer, which the baby drowned has. */
	public static LayerDefinition createLayer(final MangudaiKind kind, final boolean outer) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// The seat is a point on the back of the wolf. The rider turns about it.
		PartDefinition seat = root.addOrReplaceChild("seat", CubeListBuilder.create(),
			PartPose.offset(0.0F, ItemPlacement.RIDER_SEAT_Y, ItemPlacement.RIDER_SEAT_Z));
		RiderBoxes.Leg leg = RiderBoxes.leg(kind);
		for (RiderBoxes.Part part : outer ? RiderBoxes.outerParts(kind) : RiderBoxes.parts(kind)) {
			if (part.name().endsWith("_leg")) {
				// The legs of a rider, as a mob has them on a mount. The boxes start at the hips and turn forward and a little out.
				// The item model of a client without the mod cannot turn a box this way, so it has flat boxes.
				boolean left = part.name().startsWith("left");
				float half = leg.width() / 2.0F;
				float grow = part.boxes().get(0).grow();
				seat.addOrReplaceChild(part.name(), CubeListBuilder.create().texOffs(left ? leg.leftU() : leg.rightU(), leg.texV())
						.addBox(-half, 0.0F, -half, leg.width(), leg.length(), leg.width(), new CubeDeformation(grow)),
					PartPose.offsetAndRotation(left ? 1.0F : -1.0F, 0.0F, 0.0F, -1.4137167F, left ? -0.31415927F : 0.31415927F,
						left ? -0.07853982F : 0.07853982F));
				continue;
			}
			CubeListBuilder cubes = CubeListBuilder.create();
			for (RiderBoxes.Box box : part.boxes()) {
				cubes.texOffs(box.texU(), box.texV()).addBox(box.x(), box.y(), box.z(), box.width(), box.height(),
					box.depth(), new CubeDeformation(box.grow()));
			}
			seat.addOrReplaceChild(part.name(), cubes, PartPose.offset(part.pivotX(), part.pivotY(), part.pivotZ()));
		}
		return LayerDefinition.create(mesh, RiderBoxes.TEXTURE_SIZE, RiderBoxes.TEXTURE_SIZE);
	}

	@Override
	public void setupAnim(final WolfRenderState state) {
		super.setupAnim(state);
		LayerExtras extras = ((FabricRenderState) state).getData(LayerExtras.KEY);
		MangudaiPose pose = extras == null ? null : extras.mangudai();
		// The rider has its own look, from its eyes to the target. Without a pose it follows the head of the wolf.
		float yaw = (pose == null ? state.yRot : lookYaw(pose, state)) * DEGREES;
		float pitch = (pose == null ? state.xRot : pose.lookPitch()) * DEGREES;
		this.seat.yRot = yaw;
		this.head.xRot = pitch;
		for (ModelPart part : this.headParts) {
			part.xRot = pitch;
		}
		if (pose == null) {
			return;
		}
		this.arms(pose, pitch);
	}

	/**
	 * Moves the pose stack to the right hand of the rider, as the models of the vanilla mobs do for the item in the hand.
	 */
	public void translateToHand(final PoseStack poseStack) {
		this.seat.translateAndRotate(poseStack);
		this.rightArm.translateAndRotate(poseStack);
	}

	/** The yaw of the look of the rider against the body of the wolf, in degrees. */
	public static float lookYaw(final MangudaiPose pose, final WolfRenderState state) {
		return Mth.wrapDegrees(pose.lookYaw() - state.bodyRot);
	}

	/**
	 * The arms follow the vanilla poses. Those are the Skeleton bow pose, the Pillager crossbow poses and the Drowned
	 * trident pose.
	 */
	private void arms(final MangudaiPose pose, final float pitch) {
		MangudaiKind kind = pose.kind();
		MangudaiState.Phase phase = pose.phase();
		float progress = Mth.clamp(pose.progress(), 0.0F, 1.0F);
		this.leftArm.xRot = 0.0F;
		this.leftArm.yRot = 0.0F;
		this.rightArm.xRot = 0.0F;
		this.rightArm.yRot = 0.0F;
		switch (kind) {
			case BOW -> {
				// The aiming pose of the Skeleton, in all phases. Both arms point up at the target and the left arm turns in.
				this.rightArm.yRot = -0.1F;
				this.leftArm.yRot = 0.5F;
				this.rightArm.xRot = -(float) (Math.PI / 2.0D) + pitch;
				this.leftArm.xRot = -(float) (Math.PI / 2.0D) + pitch;
			}
			case CROSSBOW -> {
				if (phase == MangudaiState.Phase.DRAW) {
					// Reload: the right arm holds the crossbow low and the left arm pulls the string up, as a Pillager.
					this.rightArm.yRot = -0.8F;
					this.rightArm.xRot = -0.97079635F;
					this.leftArm.xRot = this.rightArm.xRot;
					this.leftArm.yRot = Mth.lerp(progress, 0.4F, 0.85F);
					this.leftArm.xRot = Mth.lerp(progress, this.leftArm.xRot, -(float) (Math.PI / 2.0D));
				} else if (phase == MangudaiState.Phase.HOLD) {
					this.rightArm.yRot = -0.3F + 0.0F;
					this.leftArm.yRot = 0.6F;
					this.rightArm.xRot = -(float) (Math.PI / 2.0D) + pitch + 0.1F;
					this.leftArm.xRot = -1.5F + pitch;
				} else {
					this.rightArm.xRot = -0.5F;
					this.leftArm.xRot = -0.5F;
				}
			}
			case SPEAR -> {
				// The goblin holds the spear forward with both hands in the charge and the thrust, lower when the wolf walks.
				boolean charge = phase != MangudaiState.Phase.WAIT;
				this.rightArm.xRot = (charge ? -(float) (Math.PI / 2.0D) : -0.9F) + pitch;
				this.leftArm.xRot = (charge ? -1.4F : -0.9F) + pitch;
				this.leftArm.yRot = 0.4F;
			}
			case TRIDENT -> {
				// The right arm goes up in the raise, then drops at the throw.
				this.rightArm.xRot = phase == MangudaiState.Phase.DRAW
					? Mth.lerp(progress, -0.5F, -(float) Math.PI + 0.2F) : -0.3F;
				this.leftArm.xRot = -0.3F;
			}
			default -> {
			}
		}
	}
}
