# Plain wolf menu: placeholder items - design

Status: draft. Input: `2026-12-02-plain-menu-placeholders.md` (approved). This file says how to build it.

## Summary

The menu has a fixed shape. It is always 9x3 with the same 27 slots. The wolf state changes only what each slot
holds and accepts. Because of this, the menu does not need to open again when a chest is attached.

## Parts

| Part                  | Kind          | Job                                                                       |
|-----------------------|---------------|---------------------------------------------------------------------------|
| `PlainLayout`         | new, pure     | Maps a slot index to a cell. No Minecraft state. Easy to unit test.       |
| `Placeholders`        | new           | Builds and caches the placeholder stacks, one for each texture.           |
| `PlainWolfView`       | changed       | `Container` over the wolf. Asks `PlainLayout` what each slot is.          |
| `PlainWolfMenu`       | changed       | `ChestMenu` 9x3. Builds one slot type for each cell kind.                 |
| `WolfActions`         | changed       | Chest attach no longer asks for a reopen.                                 |
| `WolfJsonProvider`    | changed       | Writes 9 item models and 9 item definitions.                              |

## PlainLayout

A cell is one of: `GEAR(index)`, `INDICATOR`, `CHEST(index)`, `BLANK(texture)`, `PANEL(texture)`.

- `GEAR`: slots 0, 9, 18, with gear index 0, 1, 2.
- `INDICATOR`: slot 26.
- `CHEST` and `PANEL` share the chest area, columns 4 to 7. For slot `s`, row is `s / 9` and column is `s % 9`.
  The chest index is `row * 4 + (column - 4)`. The panel texture comes from the row and column:
  row 0 is `upper_*`, row 2 is `lower_*`, column 4 is `*_left`, column 7 is `*_right`, all else is `blank`.
- `BLANK`: every other slot. The texture is always `blank`.

The panel texture names are the 9 file names in `textures/item/gui/container/slot`. One static list holds them.
Datagen and `Placeholders` both read this list, so a texture cannot be missing on one side.

## Placeholders

- One `ItemStack` for each texture: `gray_stained_glass_pane`, `item_name` literal "Placeholder",
  `item_model` `wolfarmor:<texture>_slot`.
- Build the stacks on first use, not in a static initializer, because items are not ready at class load.
- `PlainWolfView.getItem` returns a copy. A caller must never change the cached stack.
- The stack has no custom data, so it cannot equal a normal player item. This keeps `moveItemStackTo` from merging
  a player stack into a placeholder.

## PlainWolfView

- `getContainerSize()` returns 27.
- `getItem(slot)`:
  - `GEAR`: the gear container item.
  - `INDICATOR`: a chest item if `data.chest`, else empty.
  - `CHEST`: the chest inventory item if `data.chest`, else the `PANEL` placeholder of that cell.
  - `BLANK`: the placeholder.
- `removeItem`, `removeItemNoUpdate` and `setItem` act only on `GEAR` cells, and on `CHEST` cells while `data.chest`.
- The view reads the wolf state live. A chest change from another source shows at the next broadcast, with no
  extra code.
- `isEmpty` checks the gear and the chest inventory only.

## PlainWolfMenu

- Type `GENERIC_9x3`, rows 3. Replace slots 0 to 26 in the constructor, as now.
- Slot types:
  - Gear slot: as now, max stack 1, rule from `WolfMenu.fitsMainHand`, `fitsOffhand` or `WOLF_ARMOR`.
  - Indicator slot: as now. It takes a chest only while `!data.chest`. Its `set` calls `attachChestFromMenu` and
    does not schedule a reopen. The view then shows the chest at the next broadcast.
  - Chest-area slot: `mayPlace` and `mayPickup` return `data.chest`.
  - Blank slot: `mayPlace` and `mayPickup` return false.
- `clicked(slot, ...)`:
  - Slot 26 with a chest: remove the chest and close the menu, as now.
  - A blank slot, or a chest-area slot while `!data.chest`: return with no action.
  - All else: call `super`.
- The client predicts a pickup from a placeholder, because it uses the plain slot rules. The server rejects the click.
  The hash of the changed slots then differs, and the server sends the full state. The player sees a short flicker.
  This cannot be fixed without the mod. The spec accepts it.

## Datagen

`WolfJsonProvider.assets` loops over the texture list. For each texture it writes two files.

Model `models/item/gui/container/slot/<texture>.json`:

```
{ "gui_light": "front",
  "textures": { "0": "wolfarmor:item/gui/container/slot/<texture>" },
  "elements": [ { "from": [0, 0, 8], "to": [16, 16, 8],
                  "faces": { "south": { "uv": [0, 0, 16, 16], "texture": "#0" } } } ],
  "display": { "gui": { "scale": [1.125, 1.125, 1] } } }
```

Item definition `items/<texture>_slot.json`:

```
{ "oversized_in_gui": true,
  "model": { "type": "minecraft:model", "model": "wolfarmor:item/gui/container/slot/<texture>" } }
```

- `gui_light: front` gives flat light. Without it, the flat face looks darker than the slot color.
- `oversized_in_gui: true` lets the model draw outside the 16x16 item area. Without it, the client may cut the model at
  16x16 and the 1.125 scale has no effect. Check this in game first.
- The JSON builders are static methods, so a test can call them.

## Order of work

1. `PlainLayout` and its unit tests.
2. Datagen change and a `runDatagen` run. Check the 18 new files in `src/generated/resources`.
3. `Placeholders`, then `PlainWolfView`, then `PlainWolfMenu`, then `WolfActions` and `WolfChest`.
4. `./gradlew compileJava test`.
5. In game with a client without the mod and the resource pack: check both mockups, the model size and the seams.

## Tests

- `PlainLayout`: all 27 slots map to the expected cell. The 12 chest area slots map to chest index 0 to 11 with no gap.
  Each panel slot has the texture in the item table of the spec.
- Datagen builders: the model has `gui_light`, a south face and a `display.gui` scale of 1.125.
  The definition has `oversized_in_gui`.
- The texture list matches the files in `textures/item/gui/container/slot`.
- Menu behavior needs a `Wolf` and a server, so it is checked in game, as in the spec.

## Risks

- `oversized_in_gui` or `gui_light` may behave in a different way in 26.3. Read the item model code with the
  Minecraft source tool before step 2.
- A client without the pack shows a plain gray pane with a 1 pixel gap. This is accepted in the spec.
- Creative clients may middle-click clone. `clicked` returns before `super`, so this is blocked on the server.
- The menu no longer reopens after a chest attach. If the viewer sees a stale slot, add one forced
  `broadcastFullState` call in the indicator `set`.
