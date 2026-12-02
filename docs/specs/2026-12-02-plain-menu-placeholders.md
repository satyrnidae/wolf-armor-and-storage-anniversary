# Plain wolf menu: placeholder items

Status: draft. Scope: `PlainWolfMenu`, `PlainWolfView` and datagen, for clients without the mod.

## Goal

A client without the mod shows a plain chest menu. This spec replaces the 9x1 and 9x2 menus with one 9x3 menu.
Placeholder items cover every unused slot, so the menu looks like the wolf screen of the modded client.
The player cannot take a placeholder.

Reference mockup: `assets/wolfarmor/textures/gui/mockup/wolfarmor_unmodded.png` (not used at run time).

## Layout

The menu type is always `minecraft:generic_9x3`, with 27 container slots. Slot index is `row * 9 + column`.
Rows and columns count from 0, from the top left.

| Slots                        | Use                                                        |
|------------------------------|------------------------------------------------------------|
| 0, 9, 18                     | Body armor, main hand, off hand (column 0, rows 0 to 2)    |
| 26                           | Chest indicator (column 8, row 2)                          |
| 4-7, 13-16, 22-25            | Chest area (columns 4 to 7, rows 0 to 2), 4 x 3 = 12 slots |
| 1-3, 10-12, 19-21, 8, 17     | Always blank                                               |

- The wolf has a chest: the chest area holds the 12 chest slots. Chest slot `n` is at row `n / 4`, column `4 + n % 4`.
- The wolf has no chest: the chest area shows a sunken panel made of 12 placeholders. See "Item" for the texture of
  each position. The panel has no slots.
- Slot 26 shows a chest item if the wolf has a chest. Otherwise it is empty, with no placeholder. It takes a chest from
  the `wolfarmor:wolf_chests` tag.
- The chest indicator behavior is the same as before: a click removes the chest and closes the menu.
  An inserted chest attaches and reopens the menu.

## Item

Each placeholder is `minecraft:gray_stained_glass_pane` with the `item_name` "Placeholder", a `tooltip_display` with `hide_tooltip` true, and an `item_model`.
The client shows no tooltip for a placeholder, so the name never shows.
The item model changes with the position:

| Position                         | Item model key                    | Texture              |
|----------------------------------|-----------------------------------|----------------------|
| Always blank, panel center       | `wolfarmor:blank_slot`            | `blank`              |
| Panel top left (slot 4)          | `wolfarmor:upper_left_blank_slot` | `upper_left_blank`   |
| Panel top, 2 slots (5, 6)        | `wolfarmor:upper_blank_slot`      | `upper_blank`        |
| Panel top right (slot 7)         | `wolfarmor:upper_right_blank_slot`| `upper_right_blank`  |
| Panel left (slot 13)             | `wolfarmor:left_blank_slot`       | `left_blank`         |
| Panel center, 2 slots (14, 15)   | `wolfarmor:blank_slot`            | `blank`              |
| Panel right (slot 16)            | `wolfarmor:right_blank_slot`      | `right_blank`        |
| Panel bottom left (slot 22)      | `wolfarmor:lower_left_blank_slot` | `lower_left_blank`   |
| Panel bottom, 2 slots (23, 24)   | `wolfarmor:lower_blank_slot`      | `lower_blank`        |
| Panel bottom right (slot 25)     | `wolfarmor:lower_right_blank_slot`| `lower_right_blank`  |

- The item exists only in the menu view. It is never stored in the wolf data or in the world.
- The mod registers nothing. The item model is only a key that the client resolves.

## Assets

- Textures: `assets/wolfarmor/textures/item/gui/container/slot/<texture>.png`, 18x18 pixels. They are hand made.
- Item model: `assets/wolfarmor/models/item/gui/container/slot/<texture>.json`. See "Model size".
- Item definition: `assets/wolfarmor/items/<key>.json`, type `minecraft:model`, model is the item model above.
- Datagen writes the 9 models and the 9 definitions from `datagen/WolfJsonProvider.java`, from one list of textures.
- A client without the mod must have the resource pack. If it has no pack, it shows a gray glass pane.
  The tooltip stays hidden.

## Model size

A slot is 18x18 pixels. A normal item renders in 16x16 pixels, so a gap of 1 pixel shows around it.

- The model has one flat element that spans the full 16x16 model area, with the texture on the south face.
  Do not use `minecraft:item/generated`.
- The `display.gui` transform scales the model by 1.125 (18 / 16) on x and y. Rotation is 0 and translation is 0.
  The 18x18 texture then maps 1 to 1 to the pixels of the slot.
- The `display.gui` transform is the only transform that changes. Other display contexts keep the default.
- Verify in game: the placeholder covers the slot border with no gap and no overlap on the neighbor slots,
  and the panel edges join without a seam.

## Behavior

A placeholder slot is every slot in the always-blank list, and the chest area slots while the wolf has no chest.

- `PlainWolfView.getItem` returns the placeholder for its position. Keep one constant stack for each texture.
  Return a copy to each caller.
- The placeholder slot returns false from `mayPlace` and `mayPickup`.
- `PlainWolfMenu.clicked` ignores every click on a placeholder slot. This blocks pickup, quick move, swap, throw and
  the creative clone action.
- `quickMoveStack` must skip placeholder slots. `moveItemStackTo` already skips them, because `mayPlace` is false.
- `removeItem`, `removeItemNoUpdate` and `setItem` of the view do nothing for a placeholder slot.
- `isEmpty` of the view ignores the placeholders.
- After the wolf gets or loses a chest, the menu opens again. The chest area then changes between the panel and the
  chest slots.

## Code changes

- `PlainWolfMenu`: always `MenuType.GENERIC_9x3`, 3 rows. Remove the 1 row and 2 row branches.
- `PlainWolfView`: always 27 slots. Replace the slot constants with the layout above. `CHEST_INDICATOR` becomes 26.
- `PlainWolfMenu.clicked` checks slot 26 for the chest removal.

## Not in scope

- Empty gear slots keep their plain empty look. A client without the mod cannot show hints.
- The empty chest indicator slot has no placeholder. The player must see that a chest item fits.
- The modded menu does not change.

## Tests

- Without a chest, slots 4 to 7, 13 to 16 and 22 to 25 hold the placeholder of their position. A click, a shift click,
  a swap and a drop leave it in place.
- With a chest, those slots hold the chest items and take items. The always-blank slots stay placeholders.
- The wolf data does not contain a placeholder after a menu close.
- The view is empty when the gear and the chest are empty, with placeholders present.
- Slot 26 is empty when the wolf has no chest, and shows a chest when the wolf has one.
- Datagen output has 9 item models, with the `display.gui` scale of 1.125, and 9 item definitions.
