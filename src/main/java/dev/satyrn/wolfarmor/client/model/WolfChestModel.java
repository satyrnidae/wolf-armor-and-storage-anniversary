// The model of the chest on the flanks of a wolf. It has two boxes on each side, with the sway of the walk.
package dev.satyrn.wolfarmor.client.model;

import dev.satyrn.wolfarmor.world.entity.ChestParts;
import dev.satyrn.wolfarmor.world.entity.ItemPlacement;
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

/**
 * The chest on the flanks of a wolf, with the animation of ModelWolfBackpack of the 1.12 mod. The boxes, hinges and
 * tilts come from backpack_generic_model.bbmodel, see ChestParts. It sways with the walk and shakes with the body when
 * the wolf dries off.
 */
public class WolfChestModel extends EntityModel<WolfRenderState> {
	private static final float STAND_Y = ItemPlacement.STAND_Y;
	private static final float STAND_Z = ItemPlacement.STAND_Z;
	private static final float SIT_Y = ItemPlacement.SIT_Y;
	private static final float SIT_Z = ItemPlacement.SIT_Z;
	private static final float SIT_DY = ItemPlacement.SIT_DY;
	private static final float SIT_DZ = ItemPlacement.SIT_DZ;

	// Leg cycle of the vanilla wolf model, in radians per unit of walk position.
	private static final float LEG_FREQUENCY = ItemPlacement.LEG_FREQUENCY;
	private static final float SWAY_LAG = ItemPlacement.SWAY_LAG;
	private static final float SWAY_PITCH = ItemPlacement.SWAY_PITCH;
	private static final float SWAY_ROLL = ItemPlacement.SWAY_ROLL;

	private final ModelPart right;
	private final ModelPart left;

	public WolfChestModel(final ModelPart root) {
		super(root);
		this.right = root.getChild("right");
		this.left = root.getChild("left");
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		pack(mesh.getRoot(), "right", ChestParts.side(false));
		pack(mesh.getRoot(), "left", ChestParts.side(true));
		return LayerDefinition.create(mesh, ChestParts.TEXTURE_WIDTH, ChestParts.TEXTURE_HEIGHT);
	}

	private static void pack(final PartDefinition root, final String name, final ChestParts.Side side) {
		CubeListBuilder cubes = CubeListBuilder.create();
		for (ChestParts.Box box : side.boxes()) {
			cubes.texOffs(box.texU(), box.texV()).addBox(box.x(), box.y(), box.z(), box.width(), box.height(), box.depth(),
				new CubeDeformation(box.grow()));
		}
		root.addOrReplaceChild(name, cubes,
			PartPose.offsetAndRotation(side.pivotX(), side.pivotY(), side.pivotZ(), 0.0F, 0.0F, side.roll()));
	}

	@Override
	public void setupAnim(final WolfRenderState state) {
		super.setupAnim(state);

		float dy = state.isSitting ? SIT_Y + SIT_DY - STAND_Y : 0.0F;
		float dz = state.isSitting ? SIT_Z + SIT_DZ - STAND_Z : 0.0F;
		float roll = state.getBodyRollAngle(-0.16F);
		// The packs are heavy, so they follow the stride of the legs late and with a small swing. The phase is the leg phase
		// of the vanilla wolf model. A damped load has a phase lag and a lower swing than the legs.
		float phase = state.walkAnimationPos * LEG_FREQUENCY - SWAY_LAG;
		float amount = state.walkAnimationSpeed;
		float rightRoll = roll + Mth.cos(phase) * amount * SWAY_ROLL;
		float leftRoll = roll - Mth.cos(phase) * amount * SWAY_ROLL;
		float rightPitch = Mth.sin(phase) * amount * SWAY_PITCH;
		float leftPitch = -Mth.sin(phase) * amount * SWAY_PITCH;

		pose(this.right, dy, dz, rightPitch, rightRoll);
		pose(this.left, dy, dz, leftPitch, leftRoll);
	}

	/** super.setupAnim puts the part back to its rest pose, so this adds to the rest pose. */
	private static void pose(final ModelPart part, final float dy, final float dz, final float pitch, final float roll) {
		part.y += dy;
		part.z += dz;
		part.xRot = pitch;
		part.zRot += roll;
	}
}
