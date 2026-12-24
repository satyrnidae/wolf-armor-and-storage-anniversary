// The parts of the quiver, with the boxes and the poses of quiver_generic_model.bbmodel. The model of the client and the
// item models of the clients without the mod both come from this table, so both look the same. A pose is the offset in
// model pixels and the turn in degrees about x, y and z of the part. A box is the corner of the box in the frame of the
// part, before the scale of a plane. The class has no client classes, so the server can use it.
package dev.satyrn.wolfarmor.world.entity;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class QuiverParts {
	/** The kind of a part. A plane is a shaft, a tip or a back. */
	public enum Kind {
		BODY, STRAP, SHAFT, TIP, BACK
	}

	/** The look of the arrows. It sets the textures of the shafts, the fletching and the tips. */
	public enum Style {
		ARROW, SPECTRAL, TIPPED;

		public static Style of(ItemStack ammo) {
			return ammo.is(Items.SPECTRAL_ARROW) ? SPECTRAL : ammo.is(Items.TIPPED_ARROW) ? TIPPED : ARROW;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** One part. group is the name of the arrow, or an empty string for the body and the strap. */
	public record Part(String name, String group, Kind kind, float x, float y, float z, float px, float py, float pz,
		float rx, float ry, float rz) {
	}

	/** The scale of a plane in x and y. The texture strip is 16 by 5 pixels, and the plane is 8 by 2 pixels. */
	public static final float SCALE_X = 0.5F;
	public static final float SCALE_Y = 0.4F;
	/** The scale of the fletching in y and z. */
	public static final float BACK_SCALE = 0.4F;
	/** The arrows, in the order that the quiver shows them. */
	public static final List<String> ARROWS = List.of("arrow", "arrow2", "arrow3");

	public static final List<Part> ALL = List.of(
		new Part("quiver", "", Kind.BODY, -2F, -8F, 0F, -0.25535F, 7.69422F, -1.47267F, -97.7614F, 14.8687F, -2.0031F),
		new Part("strap", "", Kind.STRAP, -5F, -8F, 0F, -0.27314F, 18.0415F, 1.07337F, -4.4433F, 51.6142F, -5.642F),
		new Part("arrow_back", "arrow", Kind.BACK, 7F, -12.37997F, 16.30677F, -3.92741F, -1.33179F, -9.0712F, 164.8857F, -75.0841F, 58.9867F),
		new Part("arrow_shaft_we", "arrow", Kind.SHAFT, -8F, -9.94325F, -3.5227F, -0.3071F, 13.42936F, -1.55445F, -105.1143F, -75.0841F, 58.9867F),
		new Part("arrow_tip_we", "arrow", Kind.TIP, 5F, -9.94325F, -3.5227F, -0.3071F, 13.42936F, -1.55445F, -105.1143F, -75.0841F, 58.9867F),
		new Part("arrow_shaft_ns", "arrow", Kind.SHAFT, -8F, -12.46835F, -3.48735F, 5.27682F, 8.41178F, -1.17532F, 164.8857F, -75.0841F, 58.9867F),
		new Part("arrow_tip_ns", "arrow", Kind.TIP, 5F, -12.46835F, -3.48735F, 5.27682F, 8.41178F, -1.17532F, 164.8857F, -75.0841F, 58.9867F),
		new Part("arrow2_shaft_ns", "arrow2", Kind.SHAFT, -8F, -12.46835F, -3.48735F, 3.83087F, 8.10241F, -2.55659F, -163.3917F, -62.0081F, 25.2421F),
		new Part("arrow2_tip_ns", "arrow2", Kind.TIP, 5F, -12.46835F, -3.48735F, 3.83087F, 8.10241F, -2.55659F, -163.3917F, -62.0081F, 25.2421F),
		new Part("arrow2_back", "arrow2", Kind.BACK, 7F, -12.37997F, 16.30675F, -7.91733F, -0.91245F, -7.32231F, -163.3917F, -62.0081F, 25.2421F),
		new Part("arrow2_shaft_we", "arrow2", Kind.SHAFT, -8F, -9.94325F, -3.5227F, -1.26794F, 13.48633F, -1.32556F, -73.3917F, -62.0081F, 25.2421F),
		new Part("arrow2_tip_we", "arrow2", Kind.TIP, 5F, -9.94325F, -3.5227F, -1.26794F, 13.48633F, -1.32556F, -73.3917F, -62.0081F, 25.2421F),
		new Part("arrow3_shaft_ns", "arrow3", Kind.SHAFT, -8F, -9.94325F, -3.5227F, -0.73802F, 13.00913F, -1.99746F, -95.368F, -68.7675F, 52.3299F),
		new Part("arrow3_tip_ns", "arrow3", Kind.TIP, 5F, -9.94325F, -3.5227F, -0.73802F, 13.00913F, -1.99746F, -95.368F, -68.7675F, 52.3299F),
		new Part("arrow3_back", "arrow3", Kind.BACK, 7F, -12.37997F, 16.30677F, -4.39407F, -2.33782F, -8.21073F, 174.632F, -68.7675F, 52.3299F),
		new Part("arrow3_shaft_we", "arrow3", Kind.SHAFT, -8F, -12.46837F, -3.48734F, 5.09343F, 8.26689F, -1.92364F, 174.632F, -68.7675F, 52.3299F),
		new Part("arrow3_tip_we", "arrow3", Kind.TIP, 5F, -12.46837F, -3.48734F, 5.09343F, 8.26689F, -1.92364F, 174.632F, -68.7675F, 52.3299F));

	/**
	 * The name of the item model and the item definition of a quiver, in the namespace wolfarmor. One model has the body,
	 * the strap and the arrows, because the quiver does not move. The count is the number of arrows, 0 to 3. A quiver
	 * with no arrows has the same model for each style.
	 */
	public static String modelName(Style style, int count) {
		return count <= 0 ? "wolf_quiver_0" : "wolf_quiver_" + style.id() + "_" + count;
	}

	private QuiverParts() {
	}

	/**
	 * The transformation of the quiver in the frame of the model parts of the wolf. The quiver follows the body of the
	 * wolf. The item model has the pose of each part inside it.
	 */
	public static Matrix4f frame(boolean sitting) {
		return ItemPlacement.quiverPart(sitting, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
	}

	/**
	 * The place of a potion particle of a quiver of tipped arrows, from the position of the wolf and its body yaw in
	 * degrees. The client and the server both use it. The quiver lies on the back, a little forward of the middle.
	 */
	public static Vec3 particleAt(Vec3 wolf, float bodyYaw, boolean sitting, RandomSource random) {
		double yaw = Math.toRadians(bodyYaw);
		double height = sitting ? 0.65D : 0.85D;
		double forward = 0.1D;
		return new Vec3(wolf.x - Math.sin(yaw) * forward + (random.nextDouble() - 0.5D) * 0.2D,
			wolf.y + height + random.nextDouble() * 0.15D, wolf.z + Math.cos(yaw) * forward + (random.nextDouble() - 0.5D) * 0.2D);
	}
}
