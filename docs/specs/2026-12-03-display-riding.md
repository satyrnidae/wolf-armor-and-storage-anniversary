# Display entities that ride the wolf

Status: draft. Scope: server code (`DisplayRig`, `WolfPlacement`, a new helper), no client code, no datagen change.
The riding path replaces the teleport path. The old path is removed.
Base spec: `2026-12-02-display-entity-sync.md`. This spec replaces its rule "Do not use passengers".

## Problem

A client without the mod sees the wolf items as item display entities. The entities do not follow the wolf closely.
The rig sends a teleport packet for each entity each tick, and the client smooths it over `teleport_duration`.
The client also moves the wolf by its own smoothing. The 2 smoothings differ, so the items drift against the wolf.
`DisplayRig` hides this with `DELAY_TICKS` (2). The delay is a guess, and it fails in a turn, a jump or a fall.

## Goal

A display entity follows the position of the wolf on the client in each frame, with the same smoothing as the wolf.
A display entity may have an offset from the wolf.

## Investigation

Checked with `javap` on the merged jar of 26.3. The result is yes for the position. The yaw needs a second step.

### Passengers work for packet-only entities

- `ClientboundSetPassengersPacket` has a vehicle id and an array of passenger ids. Its public constructor takes a real
  `Entity`, but the codec reads plain ids. The server needs no real passenger. A packet that has the wolf id and the
  display ids is possible (see the design).
- `ClientPacketListener.handleSetEntityPassengersPacket` finds the vehicle and each passenger by id in the client level.
  It calls `startRiding(vehicle, force, sync)` with `force` true. The client does not run `canRide`. A passenger list
  with more than 1 entry is allowed. `Entity.canAddPassenger` allows only 1 passenger, but `force` skips that check.
  The builder must confirm this in game.
- The check of `EntityType.canSerialize` in `startRiding` runs on the server side only (`isClientSide` is false).
- The wolf on the server keeps no passenger. `wolf.isVehicle()` stays false there. So the rule "no real entity rides the
  wolf" of the Mangudai spec does not see the displays.

### The position follows the wolf

- A client ticks each passenger after its vehicle (`ClientLevel.tickPassenger`). It calls `rideTick`, which calls
  `positionRider`. The position is `vehicle.getPassengerRidingPosition(passenger)` minus
  `passenger.getVehicleAttachmentPoint(vehicle)`.
- For a `LivingEntity`, `getPassengerRidingPosition` is the position of the wolf plus the passenger attachment point.
  The attachment point comes from the dimensions of the current pose, scaled by `getScale() * getAgeScale()`. The wolf
  has the default passenger attachment of its dimensions. The display has no vehicle attachment, so that part is zero.
  `EntityAttachments.getClamped` is used. An index that is too high gives the last point, so many passengers do not
  throw.
- The wolf and each passenger render with the same partial tick interpolation, from the position of the last tick to
  the position of this tick. So the display moves with the wolf in each frame. No teleport packet and no delay are needed.
- `Entity.rideTick` and `positionRider` do not copy the yaw of the vehicle. The passenger keeps its own yaw.

### The offset

The riding position is above the wolf: the position plus (0, height, 0). A display needs another place. The client reads
only vanilla data, so the offset must be in vanilla data.

- The `transformation` of the display moves the drawn item by any offset. The matrices of `WolfPlacement` already do
  this. The new matrix is the old matrix with a move of minus the attachment point in front. The attachment point lies
  on the vertical axis, so a yaw about that axis does not change it.
- The server computes the attachment point with `wolf.getPassengerRidingPosition(display).subtract(wolf.position())`.
  The method is public. The display is not in the passenger list, so the index is -1, and the clamp gives the first point.
- A change of the attachment point (the wolf sits, grows up, or changes its scale) changes the matrices. The rig already
  compares the matrix of each slot, so it sends the change.
- An attachment point of the wolf cannot hold the offset. Attachments are in the entity type of the client, and the mod
  cannot change them for a vanilla client.

### The yaw

The display needs the body yaw of the wolf, because the matrices are in the frame of the wolf. The entity yaw does
this today. A passenger keeps the yaw that the server sent, so the server must send it again when the yaw changes.

- Option Y1: the entity yaw. The rig sends a `ClientboundTeleportEntityPacket` with the relative flags X, Y and Z and a
  zero change. The packet sets the yaw only. The matrices do not change. This is the smallest change.
- Option Y2: the yaw in the matrix. The entity yaw stays 0. The matrix gets a turn about the vertical axis, and the
  rig sends the matrix with `interpolation_duration` 1 each tick. The client turns the item with its own interpolation.
  This avoids the interaction of the interpolation of the position with the riding position (see the risks).
- Both options cost 1 small packet for each entity in each tick in which the yaw changes. A straight walk costs none.
  Today a walk costs 1 teleport packet for each entity in each tick.

## Design

### 1. `WolfRide`

A new class `display.WolfRide` has 2 jobs.

- `seat(wolf, display)`: the vector from the position of the wolf to its riding position, as in the investigation.
- `passengersPacket(wolf, displayIds)`: a `ClientboundSetPassengersPacket` with the real passengers of the wolf first
  and the display ids after them. The class builds it through a `FriendlyByteBuf` and the public codec, because the
  constructor needs an entity. The code is pure and JUnit can test it.

### 2. `DisplayRig`

- A display entity is spawned at the riding position with the entity yaw of Y1 or 0 for Y2. The rig sends the
  passenger packet right after the add-entity packets in the same bundle. The wolf must exist on the client first. The
  rig already sends only after the pairing of the wolf, because it starts in the tick hook.
- The rig no longer sends position teleports. The history of positions and `DELAY_TICKS` go away for the position. The
  yaw may keep a delay of 2 ticks, because the client wolf turns its body by its own rules, see the open questions.
- Each matrix is made as `translate(-seat) * placement`. `WolfPlacement` keeps its matrices. The rig adds the move.
- If the real passengers of the wolf change, or the rig adds or removes a display, the rig sends the whole passenger
  packet again. The vanilla server sends a passenger packet for a real change. That packet removes the displays on the
  client, so the rig must send its own packet after it. A check of the passenger list in each tick finds the change.
- Remove: the remove-entities packet stays. It also ends the ride. Order: the remove packet may come before or after the
  stop of tracking of the wolf, with the same result.
- The old teleport path goes away. The code of the position teleport, `TELEPORT_TICKS` for the position, the position
  history and the `DELAY_TICKS` position delay are deleted. No config value switches between the 2 paths.

### 3. Yaw

The first version uses Y1. If the test shows a jump of the item at a turn, use Y2. The decision is a small change of
`DisplayRig`, so it does not need a new spec.

## Approaches

| Approach   | Description                                                                    | Trade-off                                                                                         |
|------------|--------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------|
| A (picked) | Each display rides the wolf. The offset is in the matrix. The yaw is Y1 or Y2. | Exact position and no position packets. Needs an in-game check of passengers on a wolf.           |
| B          | Keep the teleports and tune the delay and `teleport_duration`.                 | No new risk. The drift stays, because 2 smoothings never match.                                   |
| C          | One display rides the wolf and the other displays ride it.                     | No gain. The yaw is not inherited, so each child needs its own. It adds depth to the client tick. |
| D          | Real invisible entities as seats.                                              | They save, tick and count in the entity limits. They break the rule that the rig is packet only.  |

## Risks and checks

These were not run in game. The builder must run them first, with a vanilla client and with the resource pack.

- A vanilla client keeps 7 or more passengers on a wolf. If not, use 1 root display with all items in a composite item
  model. This costs flexibility and is the fallback.
- A rotation packet for a passenger does not cause a jump. The interpolation handler of a display sets the position
  from its own target, and the ride sets it again in the same tick. The order of the two may give 1 frame of offset.
  Y2 avoids the question.
- The wolf as a passenger of a boat or a minecart. The displays are indirect passengers. The position must follow.
- A real rider on the wolf (`/ride`). The passenger list holds the rider first. The rider must stay.
- A wolf that is out of range. The client removes the wolf. The rig sends remove-entities on the end of tracking, and
  the order must leave no display in the air.
- Name tag and hit box of the wolf with passengers on the client. A client may show the name tag higher for a vehicle.
  The builder must look at both.
- Sitting, sleeping and baby poses. The attachment point depends on the dimensions of the pose and on the age scale.
  The test must compare the item places for each pose with and without the mod.
- A client mod that draws passengers in a special way. This is not testable here. The mod does not support such a case.

## Open questions

- The client wolf computes its own body yaw from its movement. The server `yBodyRot` can differ by a small turn at a
  fast change. Should the rig keep the yaw delay of 2 ticks? Proposal: keep it, and measure it with the riding in place.
- Can the passenger packet carry the display of another mod, for example a nameplate mod? Not tested.
- Does a 10 entity rig for a wolf with all slots full cost more than the old path in a crowd of wolves that stand still?
  The riding costs 1 packet at the start and none after it, so it should cost less.

## Tests

- JUnit: `WolfRide.passengersPacket` has the wolf id, the real passenger ids first and the display ids after them, and
  an empty display list gives only the real passengers.
- JUnit: the seat vector for a standing wolf, a sitting wolf and a baby wolf equals
  `getPassengerRidingPosition - position`, with a test double for the wolf dimensions.
- JUnit: the matrix with the seat move puts a known point of `WolfPlacement` at the same world place as the old matrix
  at the position of the wolf, for yaw 0 and for yaw 90.
- JUnit: the rig sends no position packet when only the position of the wolf changes.
- In game, with a vanilla client and the pack: walk, sprint, turn, jump, swim, sit, stand, sleep, ride a boat, unload
  the chunk and load it again, use `/ride`, and fight. Each item stays at its place in each frame, and no item stays
  behind.
- In game: count the packets of 10 walking wolves for 10 seconds, before and after. The count must drop.
