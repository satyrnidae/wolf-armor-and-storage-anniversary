// Checks the placement matrices of the display entities. The matrices must go through the transformation codec of the
// display entity. A point of the model frame must land where the wolf renderer puts it.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.math.Transformation;
import com.mojang.serialization.JsonOps;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ItemPlacementTest {
	private static List<Matrix4f> all() {
		return List.of(
			ItemPlacement.shield(false), ItemPlacement.shield(true),
			ItemPlacement.slung(false, false), ItemPlacement.slung(true, true),
			ItemPlacement.charm(false), ItemPlacement.charm(true),
			ItemPlacement.hung(false, 1.0F), ItemPlacement.hung(true, -1.0F),
			ItemPlacement.mouth(0.0F, 0.0F, 0.0F, false, true, false, false, false),
			ItemPlacement.mouth(20.0F, -15.0F, 30.0F, true, false, false, false, true),
			ItemPlacement.mouth(0.0F, 0.0F, 0.0F, false, true, true, false, false),
			ItemPlacement.mouth(0.0F, 0.0F, 0.0F, true, true, false, true, false),
			ItemPlacement.chestPack(false, true), ItemPlacement.chestPack(true, false),
			ItemPlacement.rider(0.0F), ItemPlacement.rider(-30.0F),
			ItemPlacement.riderItem(0.0F, false, false, false), ItemPlacement.riderItem(20.0F, true, false, false),
				ItemPlacement.riderItem(0.0F, false, true, false), ItemPlacement.riderItem(0.0F, false, false, true));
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
		// The matrix includes the half turn that the item display adds, so apply it first to get the model frame. A point 1
		// block in front of the hinge, in the model frame, is 1 block in front of the wolf. The model origin is 1.501 blocks
		// above the feet. The model frame has y down. The tilt is about z, so use the z axis.
		Matrix4f matrix = ItemPlacement.chestPack(false, true);
		Vector3f point = new Vector3f(0.0F, 0.0F, -1.0F);
		new Matrix4f().rotateY((float) Math.PI).transformPosition(point);
		matrix.transformPosition(point);
		// The hinge is at the model position that the chest model gives, in pixels. The point is 1 block further to the
		// front of the wolf, which is +z in the entity frame.
		ChestParts.Side side = ChestParts.side(true);
		assertEquals(-side.pivotX() / 16.0F, point.x, 0.001F);
		assertEquals(1.501F - side.pivotY() / 16.0F, point.y, 0.001F);
		assertEquals(-side.pivotZ() / 16.0F + 1.0F, point.z, 0.001F);
	}

	@Test
	void jabGoesOutAndBack() {
		assertEquals(0.0F, ItemPlacement.jab(0.0F), 0.001F);
		assertEquals(ItemPlacement.SPEAR_JAB, ItemPlacement.jab(0.5F), 0.001F);
		assertEquals(0.0F, ItemPlacement.jab(1.0F), 0.001F);
	}

	@Test
	void riderEyeIsAboveTheBackAndBehindTheMiddle() {
		var wolf = new net.minecraft.world.phys.Vec3(10.0, 64.0, 20.0);
		// Yaw 0 faces +z, so behind the middle is -z.
		var eye = ItemPlacement.riderEye(wolf, 0.0F);
		assertEquals(10.0, eye.x, 1.0E-6);
		assertEquals(64.0 + ItemPlacement.RIDER_SEAT + ItemPlacement.RIDER_EYE, eye.y, 1.0E-6);
		assertEquals(20.0 + ItemPlacement.RIDER_BACK, eye.z, 1.0E-6);
		// Yaw 90 faces -x, so behind the middle is +x.
		var turned = ItemPlacement.riderEye(wolf, 90.0F);
		assertEquals(10.0 - ItemPlacement.RIDER_BACK, turned.x, 1.0E-6);
		assertEquals(20.0, turned.z, 1.0E-6);
	}

	@Test
	void sittingMovesTheBody() {
		Vector3f standing = new Vector3f();
		Vector3f sitting = new Vector3f();
		ItemPlacement.shield(false).transformPosition(standing);
		ItemPlacement.shield(true).transformPosition(sitting);
		assertEquals(false, standing.equals(sitting, 0.001F));
	}
}
