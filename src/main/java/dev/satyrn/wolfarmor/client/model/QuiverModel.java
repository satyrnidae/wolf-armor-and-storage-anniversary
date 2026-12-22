// The quiver on the back of a wolf. The boxes, pivots and angles come from quiver_generic_model.bbmodel. That file
// lists absolute cubes in the frame of the Blockbench wolf, which has y up and x mirrored against the model frame of the
// game. The numbers here have the conversion of Blockbench for modded entities. The sign of x, y, rx and ry flips,
// and y counts from 24 pixels. The model has 4 passes. The quiver pass draws the body and the strap with the quiver
// texture. The shaft pass draws the arrow shafts and the fletching. The tip pass draws the arrow heads, so a tipped
// arrow can tint the heads and keep the shafts plain. The arrow pass draws all of them for an arrow with no tint. All
// textures are 32 by 32 pixels.
package dev.satyrn.wolfarmor.client.model;

import dev.satyrn.wolfarmor.client.renderer.entity.state.LayerExtras;
import dev.satyrn.wolfarmor.world.entity.QuiverParts;
import java.util.EnumSet;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.core.Direction;

public class QuiverModel extends EntityModel<WolfRenderState> {
	private static final float DEGREES = (float) (Math.PI / 180.0D);
	/** The names of the arrow parts. The layer draws the first N of them for N arrows. */
	private static final List<String> ARROWS = QuiverParts.ARROWS;
	/** The planes of one arrow. The name of a part is the name of the arrow, an underscore and one of these. */
	private static final List<String> PLANES = List.of("shaft_we", "tip_we", "shaft_ns", "tip_ns", "back");

	private final ModelPart quiver;
	private final ModelPart strap;
	private final List<ModelPart> arrows;
	private final Pass pass;

	/** The part of the model that one draw call shows. Each pass has its own texture and tint. */
	public enum Pass {
		/** The body and the strap, with the quiver texture. */
		QUIVER,
		/** The shafts and the fletching of the arrows. */
		SHAFTS,
		/** The heads of the arrows. A tipped arrow tints them with the potion color. */
		TIPS,
		/** The shafts, the fletching and the heads together, for arrows with no tint. */
		ARROWS
	}

	/**
	 * @param pass the part of the model to draw. The other parts stay hidden.
	 */
	public QuiverModel(final ModelPart root, final Pass pass) {
		super(root);
		this.pass = pass;
		this.quiver = root.getChild("quiver");
		this.strap = root.getChild("strap");
		this.arrows = ARROWS.stream().map(root::getChild).toList();
		if (pass != Pass.QUIVER) {
			// The body and the strap are the cubes of these 2 parts. The arrow passes skip them.
			this.quiver.skipDraw = true;
			this.strap.skipDraw = true;
			// A tip part has a name with "_tip_". The tip pass hides the other planes. The shaft pass hides the tips.
			for (int i = 0; i < this.arrows.size(); i++) {
				for (String plane : PLANES) {
					String name = ARROWS.get(i) + "_" + plane;
					this.arrows.get(i).getChild(name).visible = pass == Pass.ARROWS || name.contains("_tip_") == (pass == Pass.TIPS);
				}
			}
		}
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		for (String name : QuiverParts.ARROWS) {
			mesh.getRoot().addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
		}
		for (QuiverParts.Part part : QuiverParts.ALL) {
			PartPose pose = pose(part.px(), part.py(), part.pz(), part.rx(), part.ry(), part.rz());
			PartDefinition parent = part.group().isEmpty() ? mesh.getRoot() : mesh.getRoot().getChild(part.group());
			switch (part.kind()) {
				case BODY -> parent.addOrReplaceChild(part.name(),
					CubeListBuilder.create().texOffs(0, 0).addBox(part.x(), part.y(), part.z(), 3.0F, 8.0F, 2.0F), pose);
				case STRAP -> parent.addOrReplaceChild(part.name(),
					CubeListBuilder.create().texOffs(0, 10).addBox(part.x(), part.y(), part.z(), 12.0F, 8.0F, 1.0F), pose);
				case SHAFT -> shaft(parent, part.name(), part.x(), part.y(), part.z(), pose);
				case TIP -> tip(parent, part.name(), part.x(), part.y(), part.z(), pose);
				case BACK -> back(parent, part.name(), part.x(), part.y(), part.z(), pose);
			}
		}
		return LayerDefinition.create(mesh, 32, 32);
	}

	/**
	 * The shaft of an arrow plane. The strip of texture is 16 by 5 pixels. The shaft takes the first 13 pixels of the
	 * north face and the last 13 pixels of the south face. A box cannot slice 2 faces that way, so each face is a cube. A
	 * part scales its own offset too, so the plane has 2 parts. The outer part moves and turns. The inner part scales.
	 */
	private static void shaft(final PartDefinition arrow, final String name, final float x, final float y,
		final float z, final PartPose pose) {
		arrow.addOrReplaceChild(name, CubeListBuilder.create(), pose).addOrReplaceChild("scale",
			CubeListBuilder.create()
				.texOffs(0, 0).addBox(x, y, z, 13.0F, 5.0F, 0.0F, EnumSet.of(Direction.NORTH))
				.texOffs(6, 0).addBox(x, y, z, 13.0F, 5.0F, 0.0F, EnumSet.of(Direction.SOUTH)),
			PartPose.ZERO.scaled(QuiverParts.SCALE_X, QuiverParts.SCALE_Y, 1.0F));
	}

	/** The head of an arrow plane. It is the last 3 pixels of the strip, at pixel 13 of the north face. */
	private static void tip(final PartDefinition arrow, final String name, final float x, final float y,
		final float z, final PartPose pose) {
		arrow.addOrReplaceChild(name, CubeListBuilder.create(), pose).addOrReplaceChild("scale",
			CubeListBuilder.create().texOffs(13, 0).addBox(x, y, z, 3.0F, 5.0F, 0.0F),
			PartPose.ZERO.scaled(QuiverParts.SCALE_X, QuiverParts.SCALE_Y, 1.0F));
	}

	/** The fletching plane at the end of an arrow. It has 2 parts for the same reason as a shaft. */
	private static void back(final PartDefinition arrow, final String name, final float x, final float y,
		final float z, final PartPose pose) {
		arrow.addOrReplaceChild(name, CubeListBuilder.create(), pose).addOrReplaceChild("scale",
			CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, 0.0F, 5.0F, 5.0F),
			PartPose.ZERO.scaled(1.0F, QuiverParts.BACK_SCALE, QuiverParts.BACK_SCALE));
	}

	private static PartPose pose(final float x, final float y, final float z, final float rx, final float ry,
		final float rz) {
		return PartPose.offsetAndRotation(x, y, z, rx * DEGREES, ry * DEGREES, rz * DEGREES);
	}

	/** The quiver state of the wolf. The extras hold it. */
	@Override
	public void setupAnim(final WolfRenderState state) {
		super.setupAnim(state);
		LayerExtras extras = ((FabricRenderState) state).getData(LayerExtras.KEY);
		int shown = extras == null ? -1 : extras.quiver();
		this.quiver.visible = shown >= 0;
		this.strap.visible = shown >= 0;
		for (int i = 0; i < this.arrows.size(); i++) {
			this.arrows.get(i).visible = this.pass != Pass.QUIVER && i < shown;
		}
	}
}
