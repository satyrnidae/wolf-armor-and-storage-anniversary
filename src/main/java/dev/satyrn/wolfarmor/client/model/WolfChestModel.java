package dev.satyrn.wolfarmor.client.model;

import dev.satyrn.wolfarmor.display.WolfPlacement;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.util.Mth;

/**
 * The chest on a wolf's flanks, the geometry and animation of the 1.12 mod's ModelWolfBackpack: a two box pack on each side,
 * hinged where the wolf's body is. It sways with the walk, shakes with the body when the wolf dries off, and tips with the
 * body when the wolf sits. The texture is 16x32, same layout as the old chest.png.
 */
public class WolfChestModel extends EntityModel<WolfRenderState> {
	private static final float TILT = WolfPlacement.TILT;
	private static final float STAND_Y = WolfPlacement.STAND_Y;
	private static final float STAND_Z = WolfPlacement.STAND_Z;
	private static final float SIT_Y = WolfPlacement.SIT_Y;
	private static final float SIT_Z = WolfPlacement.SIT_Z;
	private static final float SIT_TIP_OLD = WolfPlacement.SIT_TIP_OLD;
	private static final float ATTACH_Y = WolfPlacement.ATTACH_Y;
	private static final float ATTACH_Z = WolfPlacement.ATTACH_Z;
	private static final float SIT_DY = WolfPlacement.SIT_DY;
	private static final float SIT_DZ = WolfPlacement.SIT_DZ;

	// Leg cycle of the vanilla wolf model, in radians per unit of walk position.
	private static final float LEG_FREQUENCY = WolfPlacement.LEG_FREQUENCY;
	private static final float SWAY_LAG = WolfPlacement.SWAY_LAG;
	private static final float SWAY_PITCH = WolfPlacement.SWAY_PITCH;
	private static final float SWAY_ROLL = WolfPlacement.SWAY_ROLL;

	private final ModelPart rightTop;
	private final ModelPart rightBottom;
	private final ModelPart leftTop;
	private final ModelPart leftBottom;

	public WolfChestModel(final ModelPart root) {
		super(root);
		this.rightTop = root.getChild("right_top");
		this.rightBottom = root.getChild("right_bottom");
		this.leftTop = root.getChild("left_top");
		this.leftBottom = root.getChild("left_bottom");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// The 1.12 model set mirror = true on the left boxes after adding them, which did nothing, so they were never mirrored.
		PartPose standing = PartPose.offset(0.0F, STAND_Y, STAND_Z);
		root.addOrReplaceChild("right_top", CubeListBuilder.create().texOffs(0, 0).addBox(3.0F, -2.0F, 0.0F, 2.0F, 2.0F, 5.0F), standing);
		root.addOrReplaceChild("right_bottom", CubeListBuilder.create().texOffs(0, 7).addBox(3.0F, 0.0F, 0.0F, 3.0F, 4.0F, 5.0F), standing);
		root.addOrReplaceChild("left_top", CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, -2.0F, 0.0F, 2.0F, 2.0F, 5.0F), standing);
		root.addOrReplaceChild("left_bottom", CubeListBuilder.create().texOffs(0, 23).addBox(-6.0F, 0.0F, 0.0F, 3.0F, 4.0F, 5.0F), standing);
		return LayerDefinition.create(mesh, 16, 32);
	}

	@Override
	public void setupAnim(final WolfRenderState state) {
		super.setupAnim(state);

		float y = state.isSitting ? SIT_Y + SIT_DY : STAND_Y;
		float z = state.isSitting ? SIT_Z + SIT_DZ : STAND_Z;
		float tip = 0.0F;
		float roll = state.getBodyRollAngle(-0.16F);
		// The packs are heavy, so they follow the stride of the legs late and with a small swing. The phase is the leg phase
		// of the vanilla wolf model. A damped load has a phase lag and a lower swing than the legs.
		float phase = state.walkAnimationPos * LEG_FREQUENCY - SWAY_LAG;
		float amount = state.walkAnimationSpeed;
		float rightRoll = -TILT + roll + Mth.cos(phase) * amount * SWAY_ROLL;
		float leftRoll = TILT + roll - Mth.cos(phase) * amount * SWAY_ROLL;
		float rightPitch = tip + Mth.sin(phase) * amount * SWAY_PITCH;
		float leftPitch = tip - Mth.sin(phase) * amount * SWAY_PITCH;

		pose(this.rightTop, y, z, rightPitch, rightRoll);
		pose(this.rightBottom, y, z, rightPitch, rightRoll);
		pose(this.leftTop, y, z, leftPitch, leftRoll);
		pose(this.leftBottom, y, z, leftPitch, leftRoll);
	}

	private static void pose(final ModelPart part, final float y, final float z, final float xRot, final float zRot) {
		part.y = y;
		part.z = z;
		part.xRot = xRot;
		part.zRot = zRot;
	}
}
