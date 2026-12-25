# Ender chest wolves: a wolf that carries the ender chest of its owner

Status: draft. Scope: chest item rule, a server menu for the ender inventory, a custom screen for clients with the mod,
a new plain menu layout for clients without the mod, render, tests. The user made the mockups, and the legacy chest
layer texture works (see the mockups). Reverses a decision of `2026-12-01-wolfarmor-fabric-design.md`: "The ender chest
is out of scope".

## Goal

A player attaches an ender chest to an owned wolf. The player then opens the ender inventory of the player through the
wolf.

- The wolf screen shows 27 slots, the size of an ender chest.
- Items go to the ender inventory of the owner, so they are also in the ender chest blocks of the owner.
- A client with the mod gets a new custom screen. A client without the mod gets a new plain menu layout.

## Why it was refused before

- The wolf menu has 12 chest slots in 4 columns. An ender inventory has 27. The slots do not fit that layout.
- The plain menu is a `generic_9x3` with 3 gear slots in column 0 and the chest area in columns 4 to 7. No room remains
  for 27 slots.
- The menu code assumes that the chest is a container of the wolf. The ender inventory is a container of the player.

All 3 points are solvable with a new menu class and a new layout. The rules of ownership, sitting and distance stay.

## Rules

- The mod registers nothing in a game registry. A vanilla client must join. It needs no new menu type, because the
  server uses `generic_9x6` for the plain menu.
- Only the owner opens the ender inventory. The existing owner rule of `WolfActions.mayUse` stays.
- The ender chest must not copy or duplicate an item. The wolf never holds an item of the ender inventory.
- Mixins stay thin. The decisions are in plain classes.

## Legacy

The legacy mod (`wolf-armor-and-storage-1.12.2` and the Fabric 4.x port) renders an ender chest on the wolf (texture
`entity/wolf/chest/ender_chest.png`) and has the config option `backpack.allowEnderChests` (default true, "bypasses the
enable backpacks setting"). A GUI texture `textures/gui/wolf_ender_chest.png` exists in both. The legacy code in these
sources has no menu logic for it, so the GUI texture is the only design that exists.

The GUI texture is copied to `docs/mockups/ender-chest/legacy_wolf_ender_chest.png` (256 by 256). It shows a wider panel
than the current wolf screen:

- The wolf view is a black square at the left, as in the current screen.
- A grid of 9 columns and 3 rows starts at about x 80, y 18. It holds the 27 ender slots.
- 2 gear slots sit in the left column, the second with a lock icon.
- The player inventory sits below, offset to the right, with the hotbar in a separate strip.
- 2 small sprites at the bottom left (a slot and a lock button) are the remove button states.

The builder measures the exact positions from the file. The numbers above are read from the image.

## Now

- `WolfData` has `chest` (boolean) and `chestItem` (the item that attached the chest). An empty `chestItem` means a
  plain chest of an old save.
- The tag `wolfarmor:wolf_chests` lists `minecraft:chest` and `minecraft:trapped_chest`. `WolfActions` attaches an item
  of this tag to a wolf that has no chest.
- `WolfChest.open` makes a `PlainWolfMenu` (`generic_9x3`) for a player without the mod. For a player with the mod it
  sends `OpenWolfGuiPayload` and makes a `WolfMenu`. The menu has 12 chest slots at 80, 18 (4 columns), the player
  inventory at 8, 84 and 3 gear slots at 8, 18 / 36 / 54. `GEAR_START` is `CHEST_SLOTS + 36`.
- `PlainLayout` maps slot 0 to 26 of the 9x3 menu. Column 0 is gear, columns 4 to 7 are the chest, slot 26 is the chest
  indicator and the rest is blank.
- `WolfChestLayer` draws `entity/wolf/chest.png`. `WolfExtras.hasChest` tells the layer.
- A vanilla client sees the chest of a wolf as a display entity (see the display specs), made from the item.

## Design

### 1. The chest kind

- Add `minecraft:ender_chest` to the tag `wolfarmor:wolf_chests`. Datagen writes the tag.
- A helper `WolfChestKind.of(WolfData)` returns `PLAIN` or `ENDER`. The rule is `chestItem.is(Items.ENDER_CHEST)`.
  Nothing new is saved, because `chestItem` is already saved.
- A new server option `enderChests` (default true) in the `common` section of `config/wolfarmor.yaml`. It is 1
  documented field of `WolfConfig`. If it is false, the wolf refuses the ender chest item as an item that is not a
  chest. A wolf that already carries one keeps it and its menu works.
- A wolf with an ender chest has no 12 slot inventory. `WolfStorage.of(wolf).inventory` stays empty and unused. The
  attach action needs `!data.chest`, so no items are in it.
- The remove action returns the ender chest item and nothing else. The ender inventory does not change.
- A dead wolf drops the ender chest item and the gear, and nothing from the ender inventory.
- `WolfActions` attach and remove paths use `chestItem`, so they need no new branch except the drop rule.

### 2. The ender view

A class `WolfEnderView` is a `Container` of 27 slots that wraps `player.getEnderChestInventory()`.

- `getItem`, `setItem`, `removeItem` and the others delegate to the player container.
- `stillValid(player)` returns true while the wolf is alive, the owner is the player, and the distance is at most 8
  blocks. It does not call the player container `stillValid`, because that one checks an ender chest block.
- `startOpen` and `stopOpen` call the open counter of `WolfInventory` for sitting (the wolf sits while a menu is open).
  They do not call `setActiveChest`. The result is that no lid animation plays and no block is involved.
- `setChanged` calls the player container. The change saves with the player.

The class is plain code. JUnit tests it with a `SimpleContainer` as the delegate.

### 3. Menu for a client with the mod: `WolfEnderMenu`

A new class. It does not extend `WolfMenu`, because the slot numbers differ.

- Slots 0 to 26: the ender view, 9 columns and 3 rows, row by row.
- Slots 27 to 62: the player inventory (27 and the 9 of the hotbar).
- Slots 63 to 65: the gear slots (armor, weapon, off hand), with the same rules and icons as `WolfMenu`.
- `quickMoveStack`: out of the ender view and out of a gear slot into the player inventory. Into the menu, the rules of
  `WolfMenu` for gear, and the rest to the ender view.
- The data slots of the stats stay (food, saturation, absorption), so the status panels work.
- The class shares the gear rules with `WolfMenu` through a plain helper `WolfGearRules`, taken from the static methods
  that `WolfMenu` has now (`fitsMainHand`, `fitsOffhand`, `isFood`).
- `OpenWolfGuiPayload` gets a field `kind` (a varint, 0 for the plain chest and 1 for the ender chest). The client opens
  `WolfScreen` for 0 and `WolfEnderScreen` for 1. The payload version of the multi-loader hello handshake covers the
  change, because the client and the server of one version use the same codec.

### 4. Screen for a client with the mod: `WolfEnderScreen`

The layout comes from the mockup `docs/mockups/ender-chest/anniversary.png`. The panel is 176 by 222 pixels, the size of
a `generic_9x6` screen. It is not wider than `WolfScreen`. Positions are read from the mockup (slot borders at 7, 17).

| Part             | Position (x, y)           | Note                                                                   |
|------------------|---------------------------|------------------------------------------------------------------------|
| Gear slots       | 8, 18 / 8, 36 / 8, 54     | As in `WolfScreen`. Armor, weapon, off hand, with the slot icons.      |
| Wolf view        | 25, 17 to 77, 70          | The black square, as in `WolfScreen`.                                  |
| Empty panel      | 80, 17 to 152, 70         | The place of the 4 by 3 chest. An ender wolf has no chest slots there. |
| Remove button    | 152, 54                   | The same place as in `WolfScreen`. The sprites are ender variants.     |
| Ender slots      | 8, 72 (9 columns, 3 rows) | Slots 0 to 26, row by row.                                             |
| Player inventory | 8, 140                    | The hotbar is at 8, 198.                                               |
| Title            | 8, 6                      | The wolf name, as in the mockup ("Wolf").                              |

- The texture is `textures/gui/container/wolf_ender_chest.png`. It is the area 0, 0 to 176, 222 of the mockup
  `anniversary_no_deco.png` (256 by 256 file). The slot icons, the title and the remove button are not in the texture.
  The code draws them, as `WolfScreen` does.
- The wolf view, the gear slots, the remove button and the status panels use the same code as `WolfScreen`. The shared
  parts move to a base class `AbstractWolfScreen`. `WolfScreen` and `WolfEnderScreen` extend it. A small record
  `ScreenLayout` holds the positions, so the base class has no number in it. The width is 176 in both, so the status
  panels need no change.
- The button sprites are `container/wolf/ender_chest_button`, `ender_chest_button_highlighted` and
  `ender_chest_button_selected` (16 by 16). The button removes the ender chest, as the plain button removes a chest.
- The empty panel of the mockup is plain. The builder may draw a stat or a hint in it later. Not now.

### 5. Menu for a client without the mod: `PlainEnderMenu`

The layout comes from the mockup `docs/mockups/ender-chest/unmodded.png`. The menu is a `generic_9x6` (a `ChestMenu`
with 6 rows). The first 3 rows are the plain wolf menu that exists now. The last 3 rows are the ender inventory.

```
row 0   A  [ wolf panel  ] [ chest panel ] -        A = armor, the wolf panel (columns 1 to 3) and the chest panel
row 1   W  [ wolf panel  ] [ chest panel ] -        (columns 4 to 7) are placeholder tiles, as in the plain menu now
row 2   O  [ wolf panel  ] [ chest panel ] C        W = weapon, O = off hand, C = the ender chest indicator (slot 26)
row 3   E  E  E  E  E  E  E  E  E                   E = ender slot, 27 of them in rows 3 to 5, slots 27 to 53
row 4   E  E  E  E  E  E  E  E  E
row 5   E  E  E  E  E  E  E  E  E
        player inventory (vanilla)
```

- Slots 0 to 26 use the cells of `PlainLayout` as they are. The cell of the chest area is a placeholder tile, because an
  ender wolf has no chest slots. Slot 26 is the indicator and shows the ender chest.
- `PlainLayout` gets the new kind `ENDER` and 27 more cells. Slots 27 to 53 are `Kind.ENDER` (index = slot - 27).
  `PlainLayout.SLOTS_ENDER` is 54.
- A new class `PlainEnderMenu` extends `ChestMenu` with `MenuType.GENERIC_9x6` and 6 rows. It builds the slots as
  `PlainWolfMenu` does: a replacement slot for each cell, with the rule of its place. It reuses the slot code of
  `PlainWolfMenu` for the first 27 slots.
- The ender slots wrap `WolfEnderView`, so the slot rules of the player container stay.
- A click on the indicator removes the chest, as for a plain chest. The title is the wolf name.
- The placeholder tiles use the existing textures. The ender slots are real slots and need no placeholder.

### 6. Open choice

`WolfChest.open` picks the menu by `WolfChestKind`:

| Kind  | Client with the mod                          | Client without the mod |
|-------|----------------------------------------------|------------------------|
| PLAIN | `OpenWolfGuiPayload` kind 0, `WolfMenu`      | `PlainWolfMenu` (9x3)  |
| ENDER | `OpenWolfGuiPayload` kind 1, `WolfEnderMenu` | `PlainEnderMenu` (9x6) |

### 7. Render

- A client with the mod: `WolfChestLayer` gets the kind from `WolfExtras` and picks the texture. The ender texture is
  `textures/entity/wolf/ender_chest.png`, a copy of the legacy layer texture. It has the size and the UV layout of
  `chest.png` (16 by 32), so the chest model draws it without change.
- A client without the mod: the display entity draws the item of `chestItem`, so an ender chest shows as an ender chest.
  The builder must check that the rig reads `chestItem` and not a fixed chest item.
- The sync payload of the chest (`WolfChestPayload`) gets a `kind` field, or a second boolean `ender`. Proposal: a
  varint `kind`, as in the open payload.

### 8. Interactions

- Mangudai: the rider takes its weapon from the main hand, so a wolf with an ender chest can have a rider. A spear or a
  trident needs no ammo. A bow or a crossbow takes ammo from the off hand only, never from the ender inventory. See
  `2026-12-04-copper-chest-wolves.md`, sections 7 and 8.
- Auto eat: the wolf eats from its main hand only, so the ender chest changes nothing.
- A hopper, a dispenser or another mod cannot reach the ender inventory through the wolf.
- A player in creative mode opens it as the owner. Another player cannot open it. A non-owner gets no action, as now.
- Two players: only the owner uses it. Two sessions of the same owner do not exist.
- Piglins: vanilla angers piglins when a player opens an ender chest. The wolf does not. This is a choice, see the
  questions.
- The wolf sits while the menu is open, as now. The menu closes at 8 blocks.
- An owner that is not online cannot open it, so the case of a missing ender inventory does not exist.
- Changing the owner of a wolf (a name tag or a command) changes whose ender inventory opens. The old owner keeps their
  items in their own ender chest. This is correct.

## Mockups and textures from the user

The user made the mockups and the button sprites. They are in `docs/mockups/ender-chest/`.

| File                                                                            | What it is                                                                                      |
|---------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------|
| `anniversary.png`                                                               | The custom screen as it must look, with the slot icons, the title and the remove button.        |
| `anniversary_no_deco.png`                                                       | The same screen without the decoration. It is the source of the texture `wolf_ender_chest.png`. |
| `unmodded.png`                                                                  | The plain menu (`generic_9x6`) as a vanilla player sees it. It matches section 5.               |
| `chest_button.png`, `chest_button_highlighted.png`, `chest_button_selected.png` | The 3 states of the remove button (16 by 16).                                                   |
| `legacy_ender_chest_layer.png`                                                  | The legacy chest layer texture. It is used as it is (see below).                                |
| `legacy_wolf_ender_chest.png`                                                   | The legacy screen. For reference only.                                                          |

The user also moved the 2 mockups of the plain wolf menu to `docs/mockups/wolf-chest/` and updated them
(`wolfarmor_unmodded.png` for a wolf with a chest, `wolfarmor_unmodded_no_chest.png` for a wolf without one). The first
3 rows of `unmodded.png` are pixel equal to the top 3 rows of `wolfarmor_unmodded_no_chest.png`, so the plain wolf menu
and the plain ender menu share the same top area. The 2 files are no longer in `src/main/resources/assets`. The spec
`2026-12-02-plain-menu-placeholders.md` still names the old path. The builder updates the path in that spec.

The legacy layer texture works as it is. The user checked it against the current wolf model. No new art is needed.

The builder makes these files from the mockups:

- `assets/wolfarmor/textures/gui/container/wolf_ender_chest.png`: the area 0, 0 to 176, 222 of
  `anniversary_no_deco.png`, placed at the top left of a 256 by 256 file, as `wolf.png` is.
- `assets/wolfarmor/textures/gui/sprites/container/wolf/ender_chest_button*.png`: the 3 button files, renamed.
- `assets/wolfarmor/textures/entity/wolf/ender_chest.png`: a copy of `legacy_ender_chest_layer.png` (16 by 32).

## Approaches

| Approach   | Description                                                                                                     | Trade-off                                                                                                 |
|------------|-----------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------|
| A (picked) | A wrapper container over the ender inventory of the owner. A new menu, screen and plain layout (`generic_9x6`). | No item copy. 3 new classes for the menu and screen. The plain menu has 54 slots, 27 of them ender slots. |
| B          | Give each wolf its own ender-like inventory of 27 slots, saved with the wolf.                                   | No link to the owner and no ender chest block. It is a bigger plain chest, not an ender chest. Refused.   |
| C          | Keep the 4x3 layout and show 12 of the 27 slots with a scroll bar.                                              | Reuses the screen. Scrolling in the plain menu is not possible. Refused.                                  |
| D          | A `generic_9x4` plain menu with a gear row at the bottom.                                                       | A shorter window. It loses the wolf and chest panels and does not match the mockup of the user. Refused.  |

## Risks

- The player ender container keeps an `activeChest`. If the owner has an ender chest block open on another client (a
  second session does not exist), the container `stillValid` may fail. The wrapper avoids the call. The builder checks
  it.
- A change of the ender slots by the wolf menu and by a block at the same time. Only 1 menu per player is open, so the
  two cannot run at once.
- Saving. `setChanged` on the wrapper must reach the player data. The ender inventory saves with the player. A test
  must close the menu, reload the player, and find the items.
- The base class `AbstractWolfScreen` changes `WolfScreen`, which works now. The builder must keep its layout tests
  green.
- The plain menu now has 54 slots. The slot packets and the quick move of `PlainWolfMenu` must handle 27 more slots. The
  builder must keep the quick move out of the ender slots to the player inventory, and the other way.
- A client with an old version of the mod gets a kind 1 payload that it cannot read. The hello handshake of the
  multi-loader spec carries the protocol number. Without that spec, the payload change breaks old clients. The builder
  must add the number in the same change.

## Tests

- JUnit: `WolfChestKind.of` for an empty `chestItem`, a chest, a trapped chest and an ender chest.
- JUnit: `WolfEnderView` delegates 27 slots, saves through `setChanged`, and its `stillValid` is false for a dead wolf,
  a far player and a player who is not the owner.
- JUnit: `PlainLayout` for the ender wolf has 54 cells. Slots 0 to 26 are the cells of the plain wolf menu. Slots 27 to
  53 are ender cells with index 0 to 26.
- JUnit: the `OpenWolfGuiPayload` codec round trip with kind 0 and kind 1.
- JUnit: `WolfEnderMenu` slot order. Slot 0 to 26 ender, 27 to 62 player, 63 to 65 gear.
- JUnit: the quick move rules of `WolfEnderMenu` for armor, a shield, a sword, food and a plain item.
- Game test: a player attaches an ender chest to an owned wolf. The wolf has `chest` and `chestItem` is the ender chest.
  A non-owner cannot attach one.
- Game test: the owner opens the wolf. The menu has the ender items of the owner. A change in the menu shows in the
  ender chest block of the owner.
- Game test: a player without the mod gets a `generic_9x6` menu, with the gear in column 0 of the rows 0 to 2, the ender
  chest in slot 26 and the ender items in slots 27 to 53. A click on slot 26 removes the chest.
- Game test: the remove action returns the item and leaves the ender inventory as it is. A dead wolf drops the item and
  the gear and no ender items.
- Game test: the option `enderChests` false refuses a new ender chest and keeps an old one.
- Game test: a wolf with an ender chest and an enchanted trident in the main hand has a rider. With an enchanted bow and
  arrows only in the ender inventory, it has no rider.
- Client game test: the custom screen shows 27 slots and the 3 gear slots, with a screenshot at the gui scales 1 and 2.
  The plain client path (`wolfarmor.test.noHello`) shows the 9x6 menu, with a screenshot.
- Datagen: the tag `wolf_chests` has the ender chest.

## Open questions

- Should a wolf with an ender chest also keep a small own inventory? Proposal: no. The wolf carries the ender chest in
  place of the chest.
- Should the Mangudai rider use the ender inventory as a source? Decided: no. The owner may be far from the wolf, and
  the items belong to the owner.
- Should opening the wolf anger piglins, as an ender chest does? Proposal: no. A wolf is not a block. It is a choice of
  the user.
- Should the ender chest sound play on open and close? Proposal: yes, the vanilla ender chest open and close sounds at
  the wolf, if the sound code is cheap.
- Should a player other than the owner open it if the owner trusts them? Proposal: no. A trust system does not exist.
- The empty panel at 80, 17 of the custom screen has no use now. Should it show a hint or the owner name? Proposal:
  leave it empty, as in the mockup.
- The plain menu title. Proposal: the wolf name. A title such as "Name's Ender Chest" needs a lang key.
