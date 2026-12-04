// Checks the placement matrices of the display entities. The matrices must go through the transformation codec of the
// display entity, and a point of the model frame must land where the wolf renderer puts it.
package dev.satyrn.wolfarmor.display;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.math.Transformation;
import com.mojang.serialization.JsonOps;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class WolfPlacementTest {
	private static List<Matrix4f> all() {
		return List.of(
			WolfPlacement.shield(false), WolfPlacement.shield(true),
			WolfPlacement.slung(false, false), WolfPlacement.slung(true, true),
			WolfPlacement.charm(false), WolfPlacement.charm(true),
			WolfPlacement.hung(false, 1.0F), WolfPlacement.hung(true, -1.0F),
			WolfPlacement.mouth(0.0F, 0.0F, 0.0F, false, true, false, false, false),
			WolfPlacement.mouth(20.0F, -15.0F, 30.0F, true, false, false, false, true),
			WolfPlacement.mouth(0.0F, 0.0F, 0.0F, false, true, true, false, false),
			WolfPlacement.mouth(0.0F, 0.0F, 0.0F, true, true, false, true, false),
			WolfPlacement.chestPack(false, true), WolfPlacement.chestPack(true, false),
			WolfPlacement.rider(0.0F), WolfPlacement.rider(-30.0F),
			WolfPlacement.riderItem(0.0F, false, false, false), WolfPlacement.riderItem(20.0F, true, false, false),
				WolfPlacement.riderItem(0.0F, false, true, false), WolfPlacement.riderItem(0.0F, false, false, true));
	}

	@Test
	void everyMatrixEncodes() {
		for (Matrix4f matrix : all()) {
			assertDoesNotThrow(() -> Transformation.EXTENDED_CODEC.encodeStart(JsonOps.INSTANCE,
				new Transformation(matrix)).getOrThrow());
		}
	}

	@Test
	void chestPackFrameIsTheModelFrame() {
		// The matrix includes the half turn that the item display adds, so apply it first to get the model frame.
		// A point 1 block in front of the hinge, in the frame of the model, is 1 block in front of the wolf, 1.501 blocks
		// above the feet at the model origin, and the model frame has y down. The tilt is about z, so use the z axis.
		Matrix4f matrix = WolfPlacement.chestPack(false, true);
		Vector3f point = new Vector3f(0.0F, 0.0F, -1.0F);
		new Matrix4f().rotateY((float) Math.PI).transformPosition(point);
		matrix.transformPosition(point);
		// The hinge is at the model position (0, 14, 2) pixels, so the entity position is (0, 1.501 - 14 / 16, -2 / 16),
		// and the point is 1 block further to the front of the wolf, which is +z in the entity frame.
		assertEquals(0.0F, point.x, 0.001F);
		assertEquals(1.501F - 14.0F / 16.0F, point.y, 0.001F);
		assertEquals(-2.0F / 16.0F + 1.0F, point.z, 0.001F);
	}

	@Test
	void jabGoesOutAndBack() {
		assertEquals(0.0F, WolfPlacement.jab(0.0F), 0.001F);
		assertEquals(WolfPlacement.SPEAR_JAB, WolfPlacement.jab(0.5F), 0.001F);
		assertEquals(0.0F, WolfPlacement.jab(1.0F), 0.001F);
	}

	@Test
	void riderEyeIsAboveTheBackAndBehindTheMiddle() {
		var wolf = new net.minecraft.world.phys.Vec3(10.0, 64.0, 20.0);
		// Yaw 0 faces +z, so behind the middle is -z.
		var eye = WolfPlacement.riderEye(wolf, 0.0F);
		assertEquals(10.0, eye.x, 1.0E-6);
		assertEquals(64.0 + WolfPlacement.RIDER_SEAT + WolfPlacement.RIDER_EYE, eye.y, 1.0E-6);
		assertEquals(20.0 + WolfPlacement.RIDER_BACK, eye.z, 1.0E-6);
		// Yaw 90 faces -x, so behind the middle is +x.
		var turned = WolfPlacement.riderEye(wolf, 90.0F);
		assertEquals(10.0 - WolfPlacement.RIDER_BACK, turned.x, 1.0E-6);
		assertEquals(20.0, turned.z, 1.0E-6);
	}

	@Test
	void sittingMovesTheBody() {
		Vector3f standing = new Vector3f();
		Vector3f sitting = new Vector3f();
		WolfPlacement.shield(false).transformPosition(standing);
		WolfPlacement.shield(true).transformPosition(sitting);
		assertEquals(false, standing.equals(sitting, 0.001F));
	}
}
