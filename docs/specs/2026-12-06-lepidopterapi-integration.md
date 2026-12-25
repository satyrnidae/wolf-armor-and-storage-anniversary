# LepidopterAPI integration and the wolf attachment editor

Status: draft. Depends on issue 13 (multiloader). Scope: the dependency on LepidopterAPI, Cloth Config and Architectury,
the replacement of the in-house config code, the placement record, and the 3D editor for wolf attachments.
Related specs: `2026-12-04-multiloader.md`, `2026-12-04-yaml-config.md`, `2026-12-02-mod-compatibility.md`,
`2026-12-02-display-entity-sync.md`.

## Goal

A player with the mod places the items on a wolf by eye, in a 3D editor. A server owner sets a default placement for
players without the mod.

- The editor shows a wolf and an item. The player moves, turns and scales the item, and picks a bone as its parent.
- Wolfarmor uses LepidopterAPI for config, the editor and shared helpers. It stops keeping its own copies.

## Why

- `WolfPlacement` holds about 60 constants. Each has a "tune by eye" comment. A change needs a code edit and a build.
- Players cannot adjust a placement that looks wrong with their own item model or resource pack.
- LepidopterAPI already has an item transform editor and a commented YAML serializer. Two mods that keep the same code
  is a cost with no gain.

## Goals

- Every attachment placement is a record in config, not a constant.
- A client with the mod edits its own placements in the editor, and sees them in the game.
- A server owner exports a placement from a client and pastes it into the server config. Clients that have no placement
  of their own, and clients without the mod, use that default.
- The code that draws a placement is one path, used by the editor preview and by the game layers.

## Non-goals

- An editor on the server. A dedicated server has no UI.
- A command or a packet that sends a placement from a client to the server. The owner copies text.
- Following a bone on a client without the mod. See Fixed transform.
- Simulating a wolf model on the server.
- Editing the Mangudai rider and the chest models. This spec does not change their layouts.
- A data pack source for placements. The record does not depend on its storage, so a later spec may add one.
- A change to the pendulum physics. `TotemSwing` and the hung tool swing stay in wolfarmor.

## Anti-goals

- A registry entry from the wolfarmor jar or from LepidopterAPI. A vanilla client must join. This holds for the server
  side of LepidopterAPI too, and issues 4 and 5 of LepidopterAPI carry that requirement.
- A placement that looks different in the editor and in the game.
- Two sources of config code, one in wolfarmor and one in LepidopterAPI.
- Loss of an existing option value when the config moves to LepidopterAPI.

## Approaches

| Approach                 | Storage                                                           | Server default                          | Trade-off                                           |
|--------------------------|-------------------------------------------------------------------|-----------------------------------------|-----------------------------------------------------|
| A. Config files (chosen) | Client file for personal placements, server file for defaults     | The owner pastes an exported YAML block | Reuses the config path. A restart applies a change. |
| B. Data pack files       | Server JSON in a data pack, client config for personal placements | The owner edits the data pack           | Needs a second format and a reload path.            |
| C. Both                  | Data pack defaults, config override                               | Either source                           | Most flexible. Two sources of truth.                |

The owner chose approach A. The record does not depend on the storage, so B may be added later.

## Constraints

- Minecraft 26.3, Java 25, Fabric and NeoForge (issue 13).
- The mod is required on the server and optional on the client. A vanilla client must join.
- The server fallback is a display entity. A display entity rides the wolf as a whole and cannot follow a model part.
- LepidopterAPI is Architectury based. Cloth Config and Architectury become dependencies of wolfarmor.
- Comment lines stay within 120 characters.

## Dependencies on LepidopterAPI

Wolfarmor cannot start this work before these issues in `satyrnidae/lepidopterapi` are done.

| Issue | Content                                                          |
|-------|------------------------------------------------------------------|
|     3 | Port to Minecraft 26.3                                           |
|     4 | Remove the custom test item, use a data-component item           |
|     5 | Server-side only recipes with data, no registry entries          |
|     6 | Fabric data generation helper classes                            |
|     7 | Editor: entity display, parent bone selection, export and import |
|     8 | Editor: pivot point for pendulum items                           |

Issues 3 to 5 are the contingencies of the owner. Issues 6 to 8 serve the editor and the datagen of wolfarmor.

## Design

### 1. Dependencies

- Add `lepidopterapi`, Cloth Config and Architectury API to `common` and to both loader modules.
- Wolfarmor declares LepidopterAPI as a required dependency on the server and on the client that has the mod. It is not
  listed as a dependency that a vanilla client needs.
- The multiloader platform layer keeps only code that a loader API needs. Architectury replaces the loader code that it
  covers, for example the config directory and the mod check. Check each case. Do not replace what Architectury lacks.

### 2. Config

- `WolfConfig` and `WolfClientConfig` move to the LepidopterAPI config path: annotated fields, the commented YAML
  serializer and the Cloth Config screen.
- The in-house serializer, the Javadoc processor source set and the vanilla-widget screen of issue 21 are not built.
  This design replaces the approved design of issue 21 for these parts. The migration from the JSON files stays, and so
  does the rule that a broken file never deletes admin data.
- Option comments come from the LepidopterAPI annotation. Each option keeps one comment in the file.
- Mod Menu opens the Cloth Config screen on Fabric.

### 3. Placement record

One record per attachment. The fields are:

| Field      | Meaning                                                                         |
|------------|---------------------------------------------------------------------------------|
| `bone`     | Name of the parent model part, for example `body`, `upper_body`, `head`, `tail` |
| `offset`   | x, y, z in blocks, in the space of the bone                                     |
| `rotation` | pitch, yaw, roll in degrees                                                     |
| `scale`    | Uniform or per axis, as LepidopterAPI defines it                                |
| `pivot`    | Optional point in the space of the bone. Present for items that swing           |

The attachments that the record covers:

- Back: shield, slung bow, crossbow.
- Collar: totem charm. It has a pivot.
- Side of the mane: hung tool. It has a pivot.
- Mouth: sword, trident, spear, axe, food and other items.

The default of each record equals the current constant, so a new install looks like the current mod.

Values that are not a plain transform stay in code. These are the spear jab and choke, the roll of a spear, and the
swing amplitudes. The editor edits only the static placement. If a constant mixes both, the builder splits it and keeps
the animation part in code.

### 4. Fixed transform for clients without the mod

- The server builds the matrix of a display entity from the server default placement.
- The server bakes the rest pose of the parent bone into the matrix. The result is a fixed, wolf-relative transform.
- The item does not move with the head, legs or tail on these clients. The owner accepted this.
- The rest pose of each bone comes from a table in code. The table has one test that compares it to the model.
- `WolfPlacement.matrix` is the one place that builds this matrix.

### 5. Draw path

- One class turns a placement and a bone pose into a matrix. The game layers, the display entity matrix and the editor
  preview all call it.
- A game layer on a client with the mod reads the client placement. If none is set, it reads the synced server default.
- A placement with a pivot uses the pendulum. The hang length is the distance from the pivot to the item offset. The
  swing state stays in `TotemSwing` and in the hung tool code.

### 6. Server default and sync

- The server file holds the default placements. The server reads the file at start.
- A client with the mod receives the defaults when it joins, in one payload. The client placement overrides the default
  per attachment.
- A client without the mod gets the display entities, as now (see `2026-12-02-display-entity-sync.md`).

### 7. Editor

- The editor is the LepidopterAPI transform editor, with the wolf display, the bone selection and the pivot gizmo
  (LepidopterAPI issues 7 and 8).
- Wolfarmor supplies the wolf, the preview pose, the model part names and the item for each attachment through the
  LepidopterAPI provider interface.
- The player opens the editor from the config screen. One entry exists for each attachment.
- The player saves the placement to the client file.
- The player exports a placement as a YAML block. The owner pastes the block into the server file.

### 8. Datagen

- Datagen moves to the LepidopterAPI Fabric helpers where they apply (LepidopterAPI issue 6).
- Item definitions, recipes, loot tables and advancements stay in datagen. `src/generated/resources` stays un-edited.

## Order of work

1. Wait for issue 13 and for LepidopterAPI issues 3 to 5.
2. Add the dependencies and move the config (sections 1 and 2).
3. Add the placement record and the draw path with the current constants as defaults (sections 3 to 5). No visible
   change.
4. Add the server default and the sync (section 6).
5. Add the editor after LepidopterAPI issues 7 and 8 (section 7).

Steps 3 and 4 do not need the editor. A player can edit YAML by hand until the editor exists.

## Tests

- A test that the default records give the same matrices as the current constants.
- A test that the baked matrix equals the bone pose times the placement.
- A test of the YAML round trip, and of the migration from the JSON files.
- A test that the server never writes a registry entry. The GameTest of the vanilla client join covers it.

## Left to the builder

- The exact name of each bone and the rest pose table.
- The export format details, as long as it is the config format.
- The split of each current constant between the static part and the animation part.
- Which LepidopterAPI provider interface to extend.
- The payload layout of the default sync.
