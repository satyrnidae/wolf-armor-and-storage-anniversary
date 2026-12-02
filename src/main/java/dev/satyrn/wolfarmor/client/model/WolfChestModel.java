package dev.satyrn.wolfarmor.client.model;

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
	private static final float TILT = 0.139626F;
	private static final float STAND_Y = 14.0F;
	private static final float STAND_Z = 2.0F;
	private static final float SIT_Y = 18.0F;
	private static final float SIT_Z = 0.0F;
	// The 1.12 mod tipped the packs with the sitting body, a quarter turn of pi / -4 about the hinge. They hang straight now,
	// but turning them back about the hinge would float their rear ends off the sloped body. So they're moved to where the
	// tipped pack's attach point went, ATTACH_Y and ATTACH_Z in pack pixels from the hinge, without the turn.
	private static final float SIT_TIP_OLD = (float) (Math.PI / -4.0);
	private static final float ATTACH_Y = 0.0F;
	private static final float ATTACH_Z = 2.5F;
	private static final float SIT_DY = ATTACH_Y * (float) Math.cos(SIT_TIP_OLD) - ATTACH_Z * (float) Math.sin(SIT_TIP_OLD) - ATTACH_Y;
	private static final float SIT_DZ = ATTACH_Y * (float) Math.sin(SIT_TIP_OLD) + ATTACH_Z * (float) Math.cos(SIT_TIP_OLD) - ATTACH_Z;

	// Leg cycle of the vanilla wolf model, in radians per unit of walk position.
	private static final float LEG_FREQUENCY = 0.6662F;
	// The packs lag the legs by this phase in radians. More inertia than the totem, so a longer lag and a smaller swing.
	private static final float SWAY_LAG = 1.0F;
	// Swing at full walk speed in radians. Pitch is back and forth, roll is in and out.
	private static final float SWAY_PITCH = 0.12F;
	private static final float SWAY_ROLL = 0.07F;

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
