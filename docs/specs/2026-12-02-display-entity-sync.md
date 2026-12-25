# Wolf equipment display entities for clients without the mod

Status: draft. Scope: server code and datagen. The client code does not change.

## Goal

A client with the mod draws the items of a wolf with render layers. A client without the mod sees a plain wolf.
This spec adds item display entities, so a client without the mod and with the resource pack sees the same items.

Items to show: weapons (the main hand weapon in the mouth, and the slung bow or crossbow), the shield, the side
tools, the charm, the chest pack, and food (the main hand food item in the mouth).

## Rules

- The mod registers nothing in a game registry. `Display.ItemDisplay` is a vanilla entity type.
- A client with the mod gets no display entity. It keeps the render layers and the `WolfDisplayPayload`.
- The display entities exist only in packets. The server never adds them to a level, so they do not save, tick or
  count in entity limits.
- The server sends the entities only to players that track the wolf and have no mod: `!ClientSupport.hasMod(player)`.
- A config value `displayEntities` turns the feature off. Default: on.

## Items and placement

The layers in `client/layer` set the placement of each item. The server must use the same placement, so the numbers
move to one shared class, `WolfPlacement`. It has no client classes. The layers and the server rig both use it.

| Slot       | Source                              | Anchor and pose                                   | Item shown                     |
|------------|-------------------------------------|---------------------------------------------------|--------------------------------|
| weapon     | main hand (`WolfDisplay.of`, stash) | head part, in the mouth, by weapon kind           | the real item                  |
| food       | main hand, wolf food                | head part, in the mouth, with the food roll       | the real item                  |
| shield     | off hand shield                     | body part, leaning on the back                    | the real item                  |
| slung      | first bow or crossbow               | body part, across the back                        | the real item                  |
| side 1, 2  | first 2 pickaxes, shovels, hoes     | mane part, hanging at the left and right          | the real items                 |
| charm      | totem or `wolfarmor:charms` item    | mane part, hanging from the collar                | the real item                  |
| chest      | `data.chest`                        | body part, on both flanks                         | chest item with a custom model |

- The shown stack is a copy with count 1. It leaks no data that a player cannot already see.
- The weapon and the food share the mouth entity. The main hand holds one item, so only one of them shows.
  During a meal the main hand holds the food and the weapon is in the stash. The design must check which item
  the client layer shows then, and the rig must show the same item.
- The mouth item uses the pose and the left handed mirror of `WolfMouthItemLayer`. The weapon kinds are sword,
  axe, spear and trident. Food and other items use the tool transform with the food roll of 135 degrees.
  The rule for left handed is the same as in `WolfExtras`.
- A pup shows no back items and no chest, as on the client.
- A wolf with the invisible effect shows no display entity.

### Chest model

The chest packs are a model and textures on the client. A display entity needs an item.

- `src/main/resources/models/backpack_generic_model.bbmodel` is the source of the layout. `ChestParts` reads it.
- The groups `backpack_left` and `backpack_right` are the 2 packs. Each group sets the hinge and the tilt of its pack.
- `ChestModelProvider` writes an item model and an item definition for each pack and each chest texture, with
  `ChestJson`.
- The rig uses 1 display entity for each pack. `ItemPlacement.chestPack` sets the hinge and the tilt.

### Quiver model

- `src/main/resources/models/quiver_generic_model.bbmodel` is the source of the layout. `QuiverParts` reads it.
- `QuiverModelProvider` writes an item model and an item definition for each arrow style and each number of arrows,
  with `QuiverJson`.
- The rig uses 1 display entity for the whole quiver.

## Transform

An item display has a position, a yaw and a transformation matrix. The server sets the position and the yaw from
the wolf, and sets the offset, the tilt and the scale in the matrix.

- Position: the wolf position. Yaw: `wolf.yBodyRot`. Pitch 0.
- Model frame to entity frame, with yaw 0 and +z forward: `(x, y, z) -> (x, 1.501 - y, -z)`.
- The item renderer turns the item 180 degrees about Y before it draws. The matrix must include the same turn.
- The pose of each anchor part comes from `AdultWolfModel`. The server computes it for the standing pose and the
  sitting pose:
  - body: (0, 14, 2), x turn 90 degrees. Sitting: y + 4, z - 2, x turn 45 degrees.
  - mane (upper body): (-1, 14, -3), x turn 90 degrees. Sitting: y + 2, x turn 72 degrees.
  - head: (-1, 13.5, -7).
- The matrix is `anchor pose * layer transform`, in JOML `Matrix4f`. The server must not use `PoseStack`.
- The matrix goes to the entity as 16 floats. `Transformation.EXTENDED_CODEC` accepts them.
- The display uses the `ground` item display context, as the layers use the ground model.

## Packets

Each wolf has one rig: a list of display entities with a slot, an entity id and the last sent state.
The rig is transient. It is not saved with the wolf.

- Start tracking: for each non-mod player, send add-entity and set-entity-data for each used slot, in one bundle.
- Item change or pose change: send set-entity-data for the changed entity. Add or remove entities if a slot
  fills or empties.
- Movement: each entity rides the wolf on the client, so it follows the position of the wolf. The rig sends a
  passenger packet after the add-entity packets. A change of the body yaw sends a yaw-only teleport packet.
  The design is in issue 6.
- Stop tracking, wolf removed, wolf death, change of dimension, player leaves: send remove-entities.
- The check runs in the same tick hook as `DisplaySync.tick`. A slot sends only if its state changed.
- Entity ids come from the vanilla counter, so they never collide with real entities.

A passenger follows the position of the wolf, but not the yaw. The rig sends the yaw itself.

## Limits

- No swing of the charm or the side tools. The client layers animate them. The rig is static.
- The mouth item follows the body yaw, not the head look. The first version may update the head turn at 5 degree
  steps. This is an open question, because it costs packets.
- A client without the resource pack sees a plain chest in place of the pack.
- The display entities are not outlined with the wolf glow.

## Open questions

- Should the head turn update the mouth item? If yes, at what step?
- Is a packet budget needed for a server with many wolves?

## Tests

- `WolfPlacement`: a known layer constant gives the known matrix for the standing pose and the sitting pose.
  The model to entity conversion keeps the sign of z.
- Rig: the slot list for a `WolfDisplay` with every slot filled, and with every slot empty.
- Datagen: the chest item definitions and models exist, and each model has the boxes of `ChestParts`.
- In game, on a client without the mod and with the pack: each item shows at the same place as on a client
  with the mod, for a standing wolf and for a sitting wolf, and the entities go away on stop tracking.
