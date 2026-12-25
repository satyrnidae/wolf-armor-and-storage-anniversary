// The quiver on the back of a wolf. The boxes, pivots and angles come from quiver_generic_model.bbmodel, see
// QuiverParts. The model has 4 passes. The quiver pass draws the body and the strap with the quiver texture. The shaft
// pass draws the arrow shafts and the fletching. The tip pass draws the arrow heads, so a tipped arrow can tint the
// heads and keep the shafts plain. The arrow pass draws all of them for an arrow with no tint.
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
	/** The parts of the body and the strap. */
	private final List<ModelPart> boxes;
	private final List<ModelPart> arrows;
	private final Pass pass;
	/** The posed part of each entry of QuiverParts.ASIDE, in the same order. */
	private final List<ModelPart> parts;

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
		this.parts = QuiverParts.ALL.stream()
			.map(p -> (p.group().isEmpty() ? root : root.getChild(p.group())).getChild(p.name())).toList();
		this.boxes = QuiverParts.ALL.stream().filter(p -> p.kind() == QuiverParts.Kind.BOX)
			.map(p -> root.getChild(p.name())).toList();
		this.arrows = ARROWS.stream().map(root::getChild).toList();
		if (pass != Pass.QUIVER) {
			// The arrow passes skip the cubes of the boxes. The tip pass draws the tips only. The shaft pass skips
			// them.
			this.boxes.forEach(box -> box.skipDraw = true);
			for (QuiverParts.Part part : QuiverParts.ALL) {
				if (part.kind() != QuiverParts.Kind.BOX) {
					root.getChild(part.group()).getChild(part.name()).visible =
						pass == Pass.ARROWS || (part.kind() == QuiverParts.Kind.TIP) == (pass == Pass.TIPS);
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
			if (part.kind() == QuiverParts.Kind.BOX) {
				parent.addOrReplaceChild(part.name(), cube(part, part.texU()), pose);
			} else {
				plane(parent, part, pose);
			}
		}
		return LayerDefinition.create(mesh, QuiverParts.TEXTURE_WIDTH, QuiverParts.TEXTURE_HEIGHT);
	}

	private static CubeListBuilder cube(final QuiverParts.Part part, final int texU) {
		return CubeListBuilder.create().texOffs(texU, part.texV())
			.addBox(part.x(), part.y(), part.z(), part.width(), part.height(), part.depth());
	}

	/**
	 * A plane of an arrow. A part scales its own offset too, so the plane has 2 parts. The outer part moves and turns.
	 * The inner part scales. A shaft takes a different picture area on each face, and a box cannot do that, so each of
	 * its faces is a cube.
	 */
	private static void plane(final PartDefinition arrow, final QuiverParts.Part part, final PartPose pose) {
		CubeListBuilder cubes = part.southU() == part.texU() ? cube(part, part.texU()) : CubeListBuilder.create()
			.texOffs(part.texU(), part.texV())
			.addBox(part.x(), part.y(), part.z(), part.width(), part.height(), part.depth(), EnumSet.of(Direction.NORTH))
			.texOffs(part.southU(), part.texV())
			.addBox(part.x(), part.y(), part.z(), part.width(), part.height(), part.depth(), EnumSet.of(Direction.SOUTH));
		arrow.addOrReplaceChild(part.name(), CubeListBuilder.create(), pose)
			.addOrReplaceChild("scale", cubes, PartPose.ZERO.scaled(part.scaleX(), part.scaleY(), part.scaleZ()));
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
		// A rider or a shield moves the quiver out of the way. super.setupAnim reset the poses.
		if (extras != null && (extras.mangudai() != null || !extras.shield().isEmpty())) {
			for (int i = 0; i < this.parts.size(); i++) {
				QuiverParts.Part part = QuiverParts.ASIDE.get(i);
				this.parts.get(i).loadPose(pose(part.px(), part.py(), part.pz(), part.rx(), part.ry(), part.rz()));
			}
		}
		this.boxes.forEach(box -> box.visible = shown >= 0);
		for (int i = 0; i < this.arrows.size(); i++) {
			this.arrows.get(i).visible = this.pass != Pass.QUIVER && i < shown;
		}
	}
}
