# Mangudai poses: more rider poses and exact rotations

Status: draft. Scope: datagen (rider item models), display rig (clients without the mod), client model (clients with the
mod), one shared pose table, tests. Base specs: `2026-12-02-mangudai-enchantment.md` and `2026-12-02-mangudai-design.md`.

## Goal

The rider of a Mangudai wolf shows full arm poses on a client without the mod, as it does on a client with the mod.

- Pillager reload pose for the crossbow rider.
- Trident throw pose for the drowned rider, with a follow-through after the throw.
- Spear charge pose for the goblin rider.
- Exact angles for the poses that exist now: bow aim, crossbow hold, trident raise, rest.
- Exact sitting angles for the legs.

The datagen writes all pose models. A hand written model is not allowed (rule of the project).

## Investigation: fractional rotation in 26.3

Checked with `javap` on the merged jar of 26.3. The result is yes, at 4 levels.

1. Element rotation in a model JSON accepts any angle.
   - `CuboidModelElement$Deserializer.getRotation` reads `angle` with `GsonHelper.getAsFloat`. No check against the old
     steps of 22.5 degrees exists. The old limit is gone.
   - 2 forms exist. `{origin, axis, angle}` turns about 1 axis. `{origin, x, y, z}` is `CuboidRotation$EulerXYZRotation`.
     Both read floats. A `rescale` flag exists.
   - The Euler form uses `Matrix4f.rotationZYX`. `ModelPart.translateAndRotate` uses `Quaternionf.rotationZYX`. The order
     is the same, so a pose angle of an entity model (radians) converts to an element rotation (degrees) with no change
     of axes. This is the key fact of this spec.
2. The item definition has a `transformation` field.
   - The item model types `model`, `special` and `composite` read an optional `transformation` (`Transformation.
     EXTENDED_CODEC`). It turns, moves and scales the whole model, with any float. It is a fixed value per definition.
   - The list of item model types is `empty`, `model`, `range_dispatch`, `special`, `composite`, `bundle/selected_item`,
     `select`, `condition`. No type named "rotate" exists. The field `transformation` is the rotation feature.
3. The `display` block of a model JSON takes any rotation. The translation limit is 5 and the scale limit is 4.
4. A display entity takes a full matrix in `transformation`, and it interpolates between 2 matrices
   (`start_interpolation`, `interpolation_duration`). The rig already uses this for the whole rider.

The existing code says that an item model cannot pose an arm or a leg (`RiderBoxes.rigParts`, `RiderBoxes.leg`). That
comment came from the old 22.5 degree limit. It is not true now. The builder must remove the limit comments.

Open check: no test in game was run for any of this. The builder must load 1 test model with an arm at 37.3 degrees in
the client harness before the work starts. If the bake fails, use the fallback in the approaches.

## Now

| Part                | Clients with the mod                       | Clients without the mod                         |
|---------------------|--------------------------------------------|-------------------------------------------------|
| Arms                | Vanilla angles, set in `MangudaiRiderModel`| Flat boxes that point straight forward          |
| Legs                | Sitting angles (-81, yaw 18, roll 4.5)     | Flat boxes that lie forward, no yaw or roll     |
| Head pitch          | Yes                                        | No. The rider swivels only                      |
| Crossbow reload     | Arms move in `DRAW`                        | Only the crossbow turns by `RELOAD_TILT` 70     |
| Spear charge        | Arms move in `DRAW`                        | Only the spear turns by `CHARGE_TILT` 90        |
| Trident throw       | Arm goes up, then to -17 degrees at once   | Arm stays forward. No raise, no release         |

The angles of the 2 columns come from 2 places. Nothing keeps them equal. The tilt constants are guesses.

## Design

### 1. One pose table: `RiderPoses`

A new class `display.RiderPoses` holds all angles. It has no Minecraft client import, so JUnit and datagen can read it.

- `Pose` is a record of the angles of the head (x), the right arm (x, y, z) and the left arm (x, y, z), in radians. The
  legs are not in it, because they never move.
- `RiderPoses.of(kind, phase, progress, pitch)` returns the pose. `MangudaiRiderModel.arms` calls it and then writes
  the values to the parts. The table replaces the `switch` in `arms`.
- The vanilla source of each pose is the reference. The builder reads these classes in the jar and copies the math:
  `AnimationUtils.animateCrossbowHold`, `AnimationUtils.animateCrossbowCharge`, `DrownedModel.setupAttackAnimation`
  and `SpearAnimations`.
- `RiderPoses.hand(kind, pose)` returns the matrix of the right hand, by the arm angles and the arm length. The rig uses
  it to place the weapon. It replaces `RELOAD_TILT`, `CHARGE_TILT`, `RIDER_HAND_Y` and `RIDER_HAND_FRONT`.

### 2. The poses

Angles are the vanilla values in degrees. The pitch is the look pitch of the rider (up is negative).

| Kind     | Pose            | Right arm (x, y)                | Left arm (x, y)                       |
|----------|-----------------|---------------------------------|---------------------------------------|
| bow      | aim             | -90 + pitch, -5.7               | -90 + pitch, 28.6                     |
| crossbow | rest            | -28.6, 0                        | -28.6, 0                              |
| crossbow | reload (new)    | -55.6, -45.8                    | -55.6 to -90, 22.9 to 48.7            |
| crossbow | hold            | -90 + pitch + 5.7, -17.2        | -85.9 + pitch, 34.4                   |
| trident  | rest            | -17.2, 0                        | -17.2, 0                              |
| trident  | raise           | -28.6 to -168.5, 0              | -17.2, 0                              |
| trident  | throw (new)     | -168.5 to -80, 0 in 3 ticks     | -17.2, 0                              |
| trident  | follow (new)    | -80 to -17.2, 0 in 5 ticks      | -17.2, 0                              |
| spear    | rest            | -51.6, 0                        | -51.6, 22.9                           |
| spear    | charge (new)    | -90 + pitch, 0                  | -80.2 + pitch, 22.9                   |

The values for the new poses are the first guess. The builder must compare them with the vanilla models and tune them
by eye. The reload values are the vanilla pillager values. The left arm angles in the reload run with the progress.

The throw and the follow-through need no new server phase. The server throws at the end of `DRAW`. A new `WAIT` starts
at the throw. The first 3 ticks of `WAIT` are the throw. The next 5 ticks are the follow-through. A constant
`MangudaiTiming.THROW_TICKS` (3) and `FOLLOW_TICKS` (5) holds the numbers. The client reads them from the game time and
the `phaseStart` that it has. The payload does not change.

### 3. Datagen: pose models

`WolfJsonProvider` writes one item model for each pose frame of each kind. The model has the same boxes as the rider
now, with 3 changes.

- Each arm box gets an element `rotation` with the origin at its shoulder pivot and the Euler angles of the pose in
  degrees. The arm is a normal upright box, as in the entity model. The flat turned box and `rigParts` go away.
- Each leg box gets the sitting angles as an element rotation: x -81, y -18 (left) or 18 (right), z -4.5 (left) or 4.5
  (right). The turned leg box and `RiderBoxes.leg(..., left, grow)` go away.
- The head boxes get the pitch of the frame as an element rotation about the neck.

Frames: a pose that moves is sampled at fixed progress values. A pose that depends on the pitch is sampled at pitch
steps.

| Kind     | Pose           | Frames                                           |
|----------|----------------|--------------------------------------------------|
| bow      | aim            | 9 pitch steps                                    |
| crossbow | rest           | 1                                                |
| crossbow | reload         | 4 (progress 0, 1/3, 2/3, 1)                      |
| crossbow | hold           | 9 pitch steps                                    |
| trident  | rest           | 1                                                |
| trident  | raise          | 4                                                |
| trident  | throw, follow  | 2 and 2                                          |
| spear    | rest           | 1                                                |
| spear    | charge         | 9 pitch steps                                    |

The pitch steps are 10 degrees wide, from -40 to 40. `RiderPoses.PITCH_STEP` holds the number. The names are
`mangudai_rider_<kind>_<pose>_<frame>`. The item definition of each model is a `model` entry, and the trident also has
a `composite` entry for the outer layer, as now. The count is about 50 models. Datagen makes them from 1 loop.

### 4. Rig changes

- `DisplayRig.rider` picks the item model by pose and frame. The rider item name comes from `RiderPoses`.
  The frame follows the progress. A frame change sends 1 packet.
- The pitch step comes from the look pitch of the rider. The rig sends a new model only when the step changes.
- `WolfPlacement.riderItem` takes the hand matrix of `RiderPoses.hand`, so the weapon follows the arm in each frame.
  The constants `RELOAD_TILT` and `CHARGE_TILT` go away.
- Packet budget: a reload sends 4 packets for the rider and 4 for the weapon, about 1 each 5 ticks. A throw sends about 4
  in 8 ticks. These are small set-entity-data packets. The existing spec limits the rider to 2 entities. This spec
  adds none.

### 5. Client with the mod

`MangudaiRiderModel.arms` reads `RiderPoses`, so the 2 client kinds share all numbers. The trident throw and the
follow-through are new in this model too. The legs keep their angles, which now come from the same constants as the
datagen.

## Approaches

| Approach     | Description                                                                                           | Trade-off                                                                                                           |
|--------------|-------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------|
| A (picked)   | Pose models from datagen with element rotation. One item model for each frame.                        | No new entity. About 50 small models. The frame count sets the smoothness.                                          |
| B            | Arms as 2 more display entities. Each takes a matrix, and the client interpolates between 2 matrices. | Smooth and exact, with 1 packet for each phase. It adds 2 entities for each rider, which the packet budget refused. |
| C            | The `transformation` field of the item definition, with 1 arm model and `range_dispatch` frames.      | Fewer model files, but the `transformation` is fixed for each entry and the file still has 1 entry per frame.       |
| D (fallback) | Quantize all angles to 22.5 degrees and use the old rules.                                            | Needed only if the bake test of the investigation fails. The poses look rough.                                      |

Approach A matches the rule that datagen writes all models and that the pose chooses the item model, as for the bow
stages now. Approach B stays an option if smooth motion is more important than the entity count.

## Interactions

- The held weapon models (`mangudai_bow_pull_N` and the others) stay. Only the position changes.
- Quick Charge shortens the reload. The frames follow the progress, so no change is needed.
- The glint of the enchantment stays, because the rider item is the same stack.
- A client without the resource pack sees a plain chest in place of the rider, as now.
- The standalone resource pack contains the new models. The pack task already zips `assets/`.

## Tests

- JUnit: `RiderPoses.of` for each row of the pose table, at progress 0 and 1, and at the pitch limits.
- JUnit: the pitch step function rounds to the nearest step and clamps at -40 and 40.
- JUnit: `RiderPoses.hand` for the rest pose gives the hand position of the old constants (within 0.5 pixel).
- Datagen: each model file exists, and its arm elements have a `rotation` with a non-zero angle. The element count of a
  pose model equals the box count of the part list.
- Client harness: the bake of a model with an arm at a fraction of a degree does not throw.
- In game, with and without the mod, for each kind: the poses look the same, the weapon stays in the hand, and the
  packet count of a 10 second fight is below 1 packet for each 5 ticks for each wolf.

## Open questions

- Pitch steps: 10 degrees gives 9 models for each pitch pose. Is 15 degrees (7 models) good enough?
- Should the head follow the pitch on a client without the mod? The spec says yes. It adds model changes at each step.
- Spear charge: `SpearAnimations` may give a different pose for the kinetic attack. Match the vanilla pose, or keep the
  table of this spec?
- The throw timing: 3 and 5 ticks are guesses. They should match the arm speed of a drowned.
- Should the legs show the outer rotation for the baby drowned outer layer? Proposal: yes, the same angles.
