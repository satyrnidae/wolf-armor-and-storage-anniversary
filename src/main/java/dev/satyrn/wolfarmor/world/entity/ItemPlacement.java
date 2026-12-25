// Where each item of a wolf sits on its body. The numbers are in model pixels and blocks of the wolf model. The layers
// of the client and the display entities of the server both use them. The class has no client classes, so the server
// can use it. A matrix method gives the transformation of an item display entity for one item. The entity has the
// position and the body yaw of the wolf, so the matrix holds the rest of the placement.
package dev.satyrn.wolfarmor.world.entity;

import org.joml.Matrix4f;

public final class ItemPlacement {
	// Back item layer
	// Both body parts have a 90 degree turn about x. In their local frame x is to the side, y points to the tail and z
	// points up, in model pixels. The body box spans y -2..7 and z -3..3. The mane box spans y -3..3 and z -3..4, and its
	// middle is 1 pixel to the side. Tune these by eye.
	public static final float SHIELD_Y = 6.2F / 16.0F;
	public static final float SHIELD_Z = 3.1F / 16.0F;
	// The item model of a shield in the ground context is half of the size of the shield in a hand. Twice is the size of
	// the shield of a player. This is larger, so the shield covers the whole back.
	public static final float SHIELD_SCALE = 2.7F;
	// Tilt of the shield in degrees. The top end of the shield rises to the mane.
	public static final float SHIELD_TILT = 6.0F;
	// A bow or a crossbow on the back. The body box spans y -2..7 and z -3..3, and the mane in front of it is 1 pixel
	// higher. Tune these by eye. The bow hangs across the back. The chord runs from the left shoulder to the base of the
	// tail, 20 degrees from the spine, with the belly to the right of the wolf. The bow sprite has its chord along its
	// diagonal and its belly to the upper left. So it turns 45 degrees for the spine and 20 degrees more. SLUNG_X is to
	// the left of the wolf.
	public static final float SLUNG_X = 0.15F;
	// The bow overlaps the mane, which is in front of the body (y below -2) and 1 pixel higher, so z is higher too.
	public static final float SLUNG_Y = -1.0F / 16.0F;
	public static final float SLUNG_Z = 4F / 16.0F;
	public static final float SLUNG_PITCH = 6.0F;
	public static final float BOW_TURN = 65.0F;
	// The crossbow lies in the middle of the back. The arc of the prod, at the front end of the sprite, faces the back of
	// the wolf. The stock angles up across the back to the left shoulder. The stock is 55 degrees from the spine. The turn
	// is 45 degrees for the spine and 55 degrees more. A half turn puts the front end of the sprite to the back.
	public static final float CROSSBOW_TURN = 280.0F;
	// Negative x is to the right of the wolf.
	public static final float CROSSBOW_X = -0.1F;
	public static final float CROSSBOW_Y = 0.5F / 16.0F;
	public static final float CROSSBOW_Z = 4F / 16.0F;
	public static final float SLUNG_SCALE = 1.3F;
	public static final float TOTEM_X = 1.0F / 16.0F;
	public static final float TOTEM_Y = -2.5F / 16.0F;
	public static final float TOTEM_PIVOT_Z = -2.5F / 16.0F;
	// Distance from the pivot to the middle of the totem item. It matches the pendulum length of TotemSwing.
	public static final float TOTEM_HANG = 2.5F / 16.0F;
	// The totem is a charm, about half of the size of the ground item.
	public static final float TOTEM_SCALE = 0.5F;
	// A tool that hangs from the side of the mane. The mane is about 0.19 blocks from its middle to its side. Tune by eye.
	// x is the distance from the middle of the wolf to the pivot.
	// The mane is 8 pixels wide, so its side is 0.25 blocks from the middle. The pivot is just outside of it.
	public static final float HUNG_X = 0.29F;
	// y is down. The pivot is above the middle of the mane, near its top.
	public static final float HUNG_Y = -0.12F;
	// Distance from the pivot to the middle of the tool.
	public static final float HUNG_HANG = 0.3F;
	public static final float HUNG_SCALE = 1.2F;
	// Sideways distance in sprite pixels from the middle of the sprite to the line of the handle.
	public static final float HANDLE_OFFSET_PIXELS = 0.71F;
	// The swing at full walk speed, in radians. The phase is the leg phase of the wolf, and the tool lags it.
	public static final float HUNG_PITCH = 0.3F;
	public static final float HUNG_ROLL = 0.15F;
	public static final float HUNG_LAG = 0.6F;
	public static final float LEG_FREQUENCY = 0.6662F;


	// Mouth item layer
	// Offsets from the pivot of the head part, in blocks. The snout box of the wolf runs x -0.5..2.5, y 0..3, z -5..-1 in
	// model pixels. So the tip is about -0.31 forward and the item sits a little past it. y is down. Tune these by eye. x
	// is the left of the wolf. The item shifts that way, so the mouth closes on the blade end and not on the middle of the
	// sword.
	public static final float MOUTH_X = 0.0625F + 0.1F + (float) (Math.sqrt(2.0) / 2.0 / 16.0);
	public static final float MOUTH_Y = 0.15F;
	// The mouth holds a spear at the middle of the snout, along the head.
	public static final float TRIDENT_X = 0.0625F;
	// The mouth holds the spear on its left side. x is the left of the wolf.
	public static final float SPEAR_X = 0.17F;
	// Angle in degrees that swings the haft out to the left of the wolf. The tip turns to the middle.
	// It must clear the head, the body and the chest packs, which reach 0.375 blocks to each side.
	// The spear is 15 degrees counterclockwise seen from above, from the earlier angle of 55 degrees.
	public static final float SPEAR_OUT = 40.0F;
	// The trident has its own angle, the first one tried. With the grip low on the haft, it no longer goes through the
	// wolf.
	public static final float TRIDENT_OUT = 25.0F;
	// Distance in blocks that the haft slides back along its length. Tune these by eye.
	// The grip is 8 pixels (0.5 block) further down the haft than in the first try, so the choke is 0.5 smaller.
	public static final float SPEAR_CHOKE = 0.175F;
	// The spear slides this far forward at the peak of an attack, in blocks. It goes out and comes back with the swing.
	public static final float SPEAR_JAB = 0.25F;
	// Negative, so the trident slides forward and sticks out further.
	public static final float TRIDENT_CHOKE = -0.15F;
	// The mouth holds the trident lower than the spear, in blocks. y is down.
	public static final float TRIDENT_DROP = 0.1F;
	// Turn of the spear about its haft in degrees.
	public static final float SPEAR_ROLL = 90.0F;
	// The mouth holds an axe at the middle of the haft, and the axe is larger than the ground item. Tune these by eye. The
	// middle of the haft is about 0.115 blocks from the middle of the sprite, to the right of the wolf. The item moves to
	// the left by that much, so the snout closes on the middle of the haft. The wolf chokes up on the axe. The grip moves
	// toward the head by AXE_CHOKE blocks, so the item moves back from the head.
	public static final float AXE_CHOKE = 0.1F;
	public static final float AXE_X = 0.0625F + 0.115F - AXE_CHOKE;
	public static final float AXE_SCALE = 1.3F;
	// The mouth holds the haft of the axe in the middle of the snout, which runs z -0.31..-0.06.
	public static final float AXE_Z = -0.2F;
	// Shift of the haft line to the back in the right handed pose of a sword, from the ground model of the item.
	public static final float GROUND_SHIFT = 0.088F;
	// z is forward, along the spine of the wolf.
	public static final float MOUTH_Z = -0.4F;
	// Turn about the up axis of the head. Positive is clockwise seen from above.
	public static final float MOUTH_YAW = 45.0F;
	// Extra turn of an item that is not a tool, in degrees, about the axis that points out of the face of the item.
	public static final float FOOD_ROLL = 135.0F;

	// The snout is not centered on the head part. Its box runs x -0.5..2.5 pixels, so the middle is at 1 pixel.
	public static final float SNOUT_X = 1.0F / 16.0F;


	// Chest model


	public static final float STAND_Y = 14.0F;
	public static final float STAND_Z = 2.0F;
	public static final float SIT_Y = 18.0F;
	public static final float SIT_Z = 0.0F;
	// The 1.12 mod tipped the packs with the sitting body, a quarter turn of pi / -4 about the hinge. They hang straight
	// now, but turning them back about the hinge would float their rear ends off the sloped body. So the code moves them
	// to where the attach point of the tipped pack went, ATTACH_Y and ATTACH_Z in pack pixels from the hinge, without the
	// turn.
	public static final float SIT_TIP_OLD = (float) (Math.PI / -4.0);
	public static final float ATTACH_Y = 0.0F;
	public static final float ATTACH_Z = 2.5F;
	public static final float SIT_DY = ATTACH_Y * (float) Math.cos(SIT_TIP_OLD) - ATTACH_Z * (float) Math.sin(SIT_TIP_OLD) - ATTACH_Y;
	public static final float SIT_DZ = ATTACH_Y * (float) Math.sin(SIT_TIP_OLD) + ATTACH_Z * (float) Math.cos(SIT_TIP_OLD) - ATTACH_Z;
	// The packs lag the legs by this phase in radians. More inertia than the totem, so a longer lag and a smaller swing.
	public static final float SWAY_LAG = 1.0F;
	// Swing at full walk speed in radians. Pitch is back and forth, roll is in and out.
	public static final float SWAY_PITCH = 0.12F;
	public static final float SWAY_ROLL = 0.07F;
	// The wolf renderer puts the model 1.501 blocks above the feet and turns it upside down. The matrices start here.
	private static final float MODEL_HEIGHT = 1.501F;
	private static final float PI = (float) Math.PI;
	// The poses of the body parts, from AdultWolfModel, in model pixels and radians.
	private static final float BODY_Y = 14.0F;
	private static final float BODY_Z = 2.0F;
	private static final float BODY_SIT_Y = 18.0F;
	private static final float BODY_SIT_Z = 0.0F;
	private static final float BODY_SIT_TURN = PI / 4.0F;
	private static final float MANE_X = -1.0F;
	private static final float MANE_Y = 14.0F;
	private static final float MANE_Z = -3.0F;
	private static final float MANE_SIT_Y = 16.0F;
	private static final float MANE_SIT_TURN = 1.2566371F;
	private static final float HEAD_X = -1.0F;
	private static final float HEAD_Y = 13.5F;
	private static final float HEAD_Z = -7.0F;

	// Mangudai rider
	// The rider sits on the back of the wolf, at the middle of the body box. The seat is in model pixels from the model
	// origin. The body part is at y 14 and z 2 and its box lies flat. So the top of the back is at y 11 and the middle of
	// the body is at z 4. The numbers in blocks follow from them. The eye is above the seat. The back offset is from the
	// middle of the wolf to the seat, along the spine, and it is negative to the rear. Tune these by eye.
	public static final float RIDER_SEAT_Y = 11.0F;
	public static final float RIDER_SEAT_Z = 4.0F;
	public static final float RIDER_BACK = -RIDER_SEAT_Z / 16.0F;
	public static final float RIDER_SEAT = 1.501F - RIDER_SEAT_Y / 16.0F;
	public static final float RIDER_EYE = RiderBoxes.EYE_HEIGHT / 16.0F;
	// In the item model the arms of the rider point straight forward. The weapon is in the hands, at the end of the arms.
	// The trident is in the right hand. The numbers are in blocks from the seat. y is down and the front is -z.
	public static final float RIDER_HAND_Y = -4.0F / 16.0F;
	public static final float RIDER_HAND_FRONT = 5.0F / 16.0F;
	/**
	 * The turn in degrees about x that points a crossbow down in the reload, for the rig. Flip the sign if it points up.
	 */
	public static final float RELOAD_TILT = 70.0F;
	/**
	 * The turn in degrees about x that points a spear forward in the charge, for the rig. Flip the sign if it points back.
	 */
	public static final float CHARGE_TILT = 90.0F;
	public static final float RIDER_TRIDENT_X = -3.0F / 16.0F;

	private ItemPlacement() {
	}

	/**
	 * The eye of the rider in the world. A rider shoots from here, as a skeleton shoots from its eyes. The body yaw is in
	 * degrees, with 0 facing +z, as the yaw of an entity.
	 */
	public static net.minecraft.world.phys.Vec3 riderEye(final net.minecraft.world.phys.Vec3 wolf, final float bodyYaw) {
		return riderEye(wolf, bodyYaw, RIDER_EYE);
	}

	/** The eye of the rider of a kind. Each rider has its own height of the eyes, see RiderBoxes.eyeHeight. */
	public static net.minecraft.world.phys.Vec3 riderEye(final net.minecraft.world.phys.Vec3 wolf, final float bodyYaw,
		final dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind kind) {
		return riderEye(wolf, bodyYaw, RiderBoxes.eyeHeight(kind) / 16.0F);
	}

	private static net.minecraft.world.phys.Vec3 riderEye(final net.minecraft.world.phys.Vec3 wolf, final float bodyYaw,
		final float eyeHeight) {
		double yaw = Math.toRadians(bodyYaw);
		double forwardX = -Math.sin(yaw);
		double forwardZ = Math.cos(yaw);
		return new net.minecraft.world.phys.Vec3(wolf.x + forwardX * RIDER_BACK, wolf.y + RIDER_SEAT + eyeHeight,
			wolf.z + forwardZ * RIDER_BACK);
	}

	private static float rad(final float degrees) {
		return (float) Math.toRadians(degrees);
	}

	/**
	 * The start of every matrix. The model frame is the frame of the model parts. It differs from the frame of the entity,
	 * because the wolf renderer flips the model and puts it 1.501 blocks up. The renderer of an item display turns the
	 * item by half a turn about y. The turn here and the turn in {@link #finish} cancel that turn.
	 */
	private static Matrix4f start() {
		return new Matrix4f().rotateY(PI).scale(-1.0F, -1.0F, 1.0F).translate(0.0F, -MODEL_HEIGHT, 0.0F);
	}

	private static Matrix4f finish(final Matrix4f matrix) {
		return matrix.rotateY(PI);
	}

	private static Matrix4f body(final boolean sitting) {
		return sitting
			? start().translate(0.0F, BODY_SIT_Y / 16.0F, BODY_SIT_Z / 16.0F).rotateX(BODY_SIT_TURN)
			: start().translate(0.0F, BODY_Y / 16.0F, BODY_Z / 16.0F).rotateX(PI / 2.0F);
	}

	private static Matrix4f mane(final boolean sitting) {
		return start().translate(MANE_X / 16.0F, (sitting ? MANE_SIT_Y : MANE_Y) / 16.0F, MANE_Z / 16.0F)
			.rotateX(sitting ? MANE_SIT_TURN : PI / 2.0F);
	}

	/**
	 * A part of the quiver. The quiver follows the body of the wolf. The turn and the move undo the standing pose of the
	 * body, so a standing wolf has the frame of the model parts, as the layer of the client has it. The pose is the offset
	 * in model pixels and the turn in degrees about x, y and z, in the order of a model part.
	 */
	public static Matrix4f quiverPart(final boolean sitting, final float px, final float py, final float pz,
		final float rx, final float ry, final float rz) {
		return finish(body(sitting).rotateX(rad(-90.0F)).translate(0.0F, -STAND_Y / 16.0F, -STAND_Z / 16.0F)
			.translate(px / 16.0F, py / 16.0F, pz / 16.0F).rotateZYX(rad(rz), rad(ry), rad(rx)));
	}

	/** The shield that leans on the back. */
	public static Matrix4f shield(final boolean sitting) {
		return finish(body(sitting).translate(0.0F, SHIELD_Y, SHIELD_Z).rotateX(rad(-SHIELD_TILT)).rotateZ(rad(180.0F))
			.scale(SHIELD_SCALE));
	}

	// A spear or a trident on the back uses the held model, which is long. It lies along the spine, turned a little from
	// it. Tune these by eye. The held model stands upright in its own frame, and the long axis of the body frame is y.
	public static final float POLEARM_X = -0.05F;
	public static final float POLEARM_Y = 0.0F;
	public static final float POLEARM_Z = 4F / 16.0F;
	public static final float POLEARM_TURN = 20.0F;
	public static final float POLEARM_SCALE = 0.8F;
	/** The turn in degrees about the long axis of the polearm. */
	public static final float POLEARM_ROLL = 90.0F;

	/** An item that lies along the back, like a spear or a trident. It uses the held model. */
	public static Matrix4f slungPolearm(final boolean sitting) {
		return finish(body(sitting).translate(POLEARM_X, POLEARM_Y, POLEARM_Z).rotateX(rad(-SLUNG_PITCH))
			.rotateZ(rad(POLEARM_TURN)).scale(POLEARM_SCALE).rotateY(rad(POLEARM_ROLL)));
	}

	/** The bow or the crossbow that lies across the back. */
	public static Matrix4f slung(final boolean sitting, final boolean crossbow) {
		Matrix4f matrix = body(sitting);
		if (crossbow) {
			matrix.translate(CROSSBOW_X, CROSSBOW_Y, CROSSBOW_Z);
		} else {
			matrix.translate(SLUNG_X, SLUNG_Y, SLUNG_Z);
		}
		return finish(matrix.rotateX(rad(-SLUNG_PITCH)).rotateZ(rad(crossbow ? CROSSBOW_TURN : BOW_TURN))
			.scale(SLUNG_SCALE));
	}

	/** The rider on the back of the wolf. The head yaw is in degrees against the body. The rider turns with the head. */
	public static Matrix4f rider(final float headYaw) {
		return finish(start().translate(0.0F, RIDER_SEAT_Y / 16.0F, RIDER_SEAT_Z / 16.0F).rotateY(rad(headYaw)));
	}

	/** The weapon in the hands of the rider. The half turn about z undoes the flip of the model frame. */
	public static Matrix4f riderItem(final float headYaw, final boolean trident, final boolean reload,
		final boolean charge) {
		return riderItem(headYaw, trident, reload, charge, 0.0F);
	}

	/** The same, with the forward slide of a spear in the thrust, in blocks. See {@link #jab}. */
	public static Matrix4f riderItem(final float headYaw, final boolean trident, final boolean reload,
		final boolean charge, final float jab) {
		Matrix4f matrix = start().translate(0.0F, RIDER_SEAT_Y / 16.0F, RIDER_SEAT_Z / 16.0F).rotateY(rad(headYaw));
		// The arms of the rider point straight forward in the item model, so the hands are at the end of the arms.
		if (trident) {
			matrix.translate(RIDER_TRIDENT_X, RIDER_HAND_Y, -RIDER_HAND_FRONT);
		} else {
			matrix.translate(0.0F, RIDER_HAND_Y, -RIDER_HAND_FRONT);
		}
		if (reload) {
			// The arms have a fixed pose here. A crossbow in the reload points down at the ground, as in the arm pose.
			matrix.rotateX(rad(RELOAD_TILT));
		}
		if (charge) {
			// A spear in the charge points forward, along the arms. In the idle pose it stands up.
			matrix.rotateX(rad(CHARGE_TILT));
		}
		return finish(matrix.rotateZ(PI).translate(0.0F, jab, 0.0F));
	}

	/** The charm that hangs from the collar, without the swing. */
	public static Matrix4f charm(final boolean sitting) {
		return finish(mane(sitting).translate(TOTEM_X, TOTEM_Y, TOTEM_PIVOT_Z).translate(0.0F, 0.0F, -TOTEM_HANG)
			.rotateX(rad(90.0F)).scale(TOTEM_SCALE));
	}

	/** A tool that hangs from the side of the mane, without the swing. The side is 1 for the left and -1 for the right. */
	public static Matrix4f hung(final boolean sitting, final float side) {
		float maneY = sitting ? MANE_SIT_Y : MANE_Y;
		// The code uses only the position of the mane. The tool hangs straight down, also when the wolf sits.
		return finish(start().translate(side * HUNG_X, maneY / 16.0F + HUNG_Y, MANE_Z / 16.0F)
			.translate(0.0F, HUNG_HANG, 0.0F).rotateY(rad(-90.0F))
			.translate(-side * HANDLE_OFFSET_PIXELS * 0.5F * HUNG_SCALE / 16.0F, 0.0F, 0.0F)
			.rotateZ(rad(180.0F)).rotateZ(rad(45.0F)).scale(HUNG_SCALE));
	}

	/**
	 * The forward slide of the spear for a swing, in blocks. The swing is the progress of the attack, 0 to 1. The spear
	 * goes from its choke to SPEAR_JAB further forward at the middle of the swing, then back.
	 */
	public static float jab(final float swing) {
		return SPEAR_JAB * (float) Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, swing)));
	}

	/** The sideways offset for the wolf. A left handed wolf gets the mirror about the middle of the snout. */
	private static float mirrorX(final float x, final float side) {
		return side > 0.0F ? x : 2.0F * SNOUT_X - x;
	}

	/**
	 * The item in the mouth. The head angles are in degrees. They are the turn of the head against the body, the pitch and
	 * the roll (the tilt of the head). The kind of the item picks the pose, as in the mouth layer of the client.
	 */
	public static Matrix4f mouth(final float headYaw, final float headPitch, final float headRoll, final boolean leftHanded,
		final boolean tool, final boolean spear, final boolean trident, final boolean axe) {
		return mouth(headYaw, headPitch, headRoll, leftHanded, tool, spear, trident, axe, 0.0F);
	}

	/** The same, with the forward slide of a spear in blocks. See {@link #jab}. */
	public static Matrix4f mouth(final float headYaw, final float headPitch, final float headRoll, final boolean leftHanded,
		final boolean tool, final boolean spear, final boolean trident, final boolean axe, final float jab) {
		Matrix4f matrix = start().translate(HEAD_X / 16.0F, HEAD_Y / 16.0F, HEAD_Z / 16.0F);
		matrix.rotateY(rad(headYaw)).rotateX(rad(headPitch)).rotateZ(rad(headRoll));
		float side = leftHanded ? -1.0F : 1.0F;
		if (spear || trident) {
			matrix.translate(mirrorX(spear ? SPEAR_X : TRIDENT_X, side), spear ? MOUTH_Y : MOUTH_Y + TRIDENT_DROP, MOUTH_Z);
			matrix.rotateY(rad(side * (spear ? SPEAR_OUT : TRIDENT_OUT)));
			matrix.rotateX(rad(-90.0F)).rotateY(rad(180.0F));
			if (spear) {
				matrix.rotateY(rad(side * SPEAR_ROLL));
			}
			matrix.translate(0.0F, spear ? -SPEAR_CHOKE + jab : -TRIDENT_CHOKE, 0.0F);
			return finish(matrix);
		}
		float z;
		if (axe) {
			z = AXE_Z + GROUND_SHIFT;
		} else {
			z = side > 0.0F ? MOUTH_Z : MOUTH_Z + 2.0F * GROUND_SHIFT;
		}
		matrix.translate(mirrorX(axe ? AXE_X : MOUTH_X, side), MOUTH_Y, z);
		if (axe && side > 0.0F) {
			matrix.rotateX(rad(180.0F));
		}
		matrix.rotateY(rad(side > 0.0F ? MOUTH_YAW : -(MOUTH_YAW + 90.0F)));
		matrix.rotateX(rad(90.0F));
		if (axe) {
			matrix.scale(AXE_SCALE);
		} else if (!tool) {
			matrix.rotateZ(rad(side * FOOD_ROLL));
		}
		return finish(matrix);
	}

	/**
	 * One pack of the chest, without the swing. The model of the pack uses the frame of the pack hinge, in model pixels,
	 * so the matrix only moves and tilts that frame. The left pack tilts one way and the right pack the other way.
	 */
	public static Matrix4f chestPack(final boolean sitting, final boolean left) {
		ChestParts.Side side = ChestParts.side(left);
		float y = side.pivotY() + (sitting ? SIT_Y + SIT_DY - STAND_Y : 0.0F);
		float z = side.pivotZ() + (sitting ? SIT_Z + SIT_DZ - STAND_Z : 0.0F);
		return finish(start().translate(side.pivotX() / 16.0F, y / 16.0F, z / 16.0F).rotateZ(side.roll()));
	}
}
