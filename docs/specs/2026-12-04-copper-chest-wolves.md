# Copper chest wolves: a chest of 27 slots that a Copper Golem empties

Status: approved. Scope: a new chest kind, a golem behavior, a menu and screen that reuse the ender layout, a render
with 4 weathering steps, a rule that a wolf never uses or shows the chest items, a change that moves the Mangudai weapon
from the chest to the main hand, ammo in the off hand with a quiver, and the end of the chest charm, tests. Depends on
the pull request "Add ender chest wolves" (`2026-12-04-ender-chest-wolves.md`). That pull request adds `WolfChestKind`,
`AbstractWolfScreen`, `ScreenLayout`, `WolfEnderMenu`, `PlainEnderMenu` and the `kind` field of the chest and open
payloads. This spec builds on them. If the pull request changes, this spec changes. The code wins.

## Goal

A player attaches a copper chest to an owned wolf. The chest holds 27 items. A Copper Golem takes items from the wolf,
as it takes items from a copper chest block.

- The wolf is a source of items for a Copper Golem. It is never a destination.
- The menu has the layout of the ender chest wolf and 27 slots that belong to the wolf.
- A client with the mod sees the copper chest in 4 weathering steps. A vanilla client sees the same steps.
- The weathering step never changes while the chest is on the wolf.
- The wolf never uses or shows an item of the copper chest.
- The Mangudai weapon is the main hand item. A wolf with a copper or an ender chest can have a rider.
- Ammo in the off hand or the plain chest shows as a quiver. A chest charm no longer works.

## Rules

- The mod registers nothing in a game registry. A vanilla client must join. The plain menu is a `generic_9x6`.
- Mixins stay thin. The decisions are in plain classes.
- A copper chest must not copy or lose an item. The golem moves items out of the wolf container and nowhere else.
- The existing owner, sitting and distance rules of `WolfActions.mayUse` stay.

## Vanilla facts (26.3 source)

- `CopperGolemAi` sets the sources to blocks of the tag `copper_chests` and the destinations to `chest` and
  `trapped_chest`.
- `TransportItemsBetweenContainers` finds a target by a scan of the `ChestBlockEntity` objects of loaded chunks. The
  search box is 32 blocks wide and 8 blocks high. The record `TransportItemTarget` holds a `BlockPos`, a `BlockEntity`
  and a `BlockState`. The range check uses the collision shape of the block. An entity cannot be a target.
- A pickup moves up to 16 items of the first non-empty stack into the main hand. A golem with an item in the main hand
  delivers the item to a destination chest with the vanilla behavior. A golem with an empty hand picks up.
- A visit takes 60 ticks. The golem opens the container at tick 1, plays a sound at tick 9 and closes at tick 60.

## Now

- `WolfInventory` has `SIZE` 12. `WolfData.inventory` is the container of the plain chest.
- `WolfChestKind` is `PLAIN` or `ENDER`. The kind comes from `chestItem`, which is saved.
- The tag `wolfarmor:wolf_chests` lists `chest`, `trapped_chest` and `ender_chest`.
- Code that reads `data.inventory` outside the menus, the drops and the save code:
  - `WolfAutoEat` (the meal from the chest and the heal food search)
  - `Mangudai` and `MangudaiAmmo` (the weapon and the ammo of the rider)
  - `WolfDisplay` (the slung item, the side tools and the charm on the body)
  - the food count in the name tag, which comes from the auto eat code
- A client with the mod draws the chest in `WolfChestLayer`. A vanilla client sees item display entities with the models
  `wolf_<kind>_chest_left` and `wolf_<kind>_chest_right`, which datagen writes.

## Design

### 1. The chest kind and the step

- `WolfChestKind` gets the value `COPPER` (payload code 2).
- `WolfChestKind.of(Item)` returns `COPPER` for the 4 copper chest items and the 4 waxed copper chest items. The builder
  uses the vanilla item tag for copper chests if it exists. If it does not, the builder lists the 8 items.
- A new enum `CopperStep` has `UNAFFECTED`, `EXPOSED`, `WEATHERED` and `OXIDIZED`. `CopperStep.of(Item)` maps the 8
  items to a step. A waxed item has the step of its unwaxed item. Nothing new is saved, because `chestItem` is saved.
- Datagen adds the 8 items to the tag `wolfarmor:wolf_chests`.
- A new server option `copperChests` (default true) refuses a new copper chest, as `enderChests` does. A wolf that
  carries one keeps it. The builder puts the option in the config system that exists when the work starts (see
  `2026-12-04-yaml-config.md`).
- A new server option `golemPickup` (default true) switches section 4 off.
- The weathering step cannot change on a wolf. Weathering is a random tick of a block, and a wolf holds an item. No code
  needs to stop it. No action of a player (an axe, honeycomb or lightning) changes the item of a wolf. The remove action
  returns the same item that the player attached.

### 2. The container

- `WolfInventory` gets a size per kind. `PLAIN` has 12 slots. `COPPER` has 27 slots.
- The attach action creates the container for the kind. The save code writes the size, and the load code reads a list of
  any size up to 27. A save of an old wolf has 12 slots and loads as a plain chest.
- Remove, death drop and owner change use the plain chest rules. The chest item and all items drop.
- A new helper `WolfData.carried()` returns the container that the wolf may use. For `PLAIN` it is `inventory`. For
  `COPPER` and `ENDER` it is an empty container. Section 3 explains the reason.

### 3. The wolf does not use or show the items

The copper chest is storage for the owner and for golems only.

- Every reader in the list of "Now" reads `data.carried()` and not `data.inventory`. This covers the heal food search,
  the meal, the chest ammo of section 8, the slung item and the side tools. Sections 7 and 9 remove the Mangudai weapon
  and the charm from the chest readers.
- The name tag shows no food count for a wolf with a copper chest. A wolf with a copper chest and food in the main hand
  shows the hand food as it does now.
- A wolf with a copper chest and auto eat on eats from the main hand only.
- A test must fail if a new reader uses `data.inventory` directly. The builder adds a JUnit test that scans the source
  of `world/entity` for `inventory` reads outside the allowed classes.

### 4. The golem behavior: `PickUpFromWolf`

A new plain class. One mixin on `CopperGolemAi` adds it to the idle activity at a priority before
`TransportItemsBetweenContainers`. The vanilla behavior delivers the item after the pickup.

Start conditions:

- The golem main hand is empty, the golem is not leashed and does not panic, and the transport cooldown is absent.
- A wolf is a target if it is tamed, has a copper chest, is sitting, is alive, and has at least one item.
- The wolf is within 32 blocks horizontally and 8 blocks vertically of the golem. The golem has a path to the wolf.
- No player has the wolf menu open (`data.inventory.isOpen()` is false), and no other golem has a claim on the wolf.
- The `golemPickup` option is true.

Run:

- The golem takes the wolf as the target if it is closer than the closest copper chest block. The builder uses the
  distance to the wolf and the distance to the block target of the vanilla search. The vanilla visited memory stores the
  position of the wolf, so a golem does not visit the same wolf twice in a cycle.
- The golem walks to the wolf with the vanilla walk target. The golem faces the wolf.
- A claim is a short lived entry of the wolf in a server map (`WolfGolemClaims`). The claim expires after 80 ticks.
- At 2 blocks or less, the golem plays the get animation (`CopperGolemState.GETTING_ITEM`). It plays the sound
  `COPPER_GOLEM_ITEM_GET` at tick 9 of the visit.
- At tick 60, if the wolf is still sitting and still within 2 blocks, the golem moves up to 16 items of the first
  non-empty stack into the main hand. It calls `setChanged` on the container. Otherwise the golem does nothing and the
  claim ends.
- The golem does not call `startOpen` on the wolf container. The wolf stays sitting and the menu code is not involved.
- No lid or block animation plays, because no block is involved.
- A golem with an item in the hand uses the vanilla delivery. A wolf is never a destination.

### 5. Menu and screen

The layout is the layout of the ender chest wolf: a `generic_9x6` plain menu and the screen of 176 by 222 pixels.

- `WolfEnderMenu` and `PlainEnderMenu` become menus for a container of 27 slots. The ender kind passes the ender view.
  The copper kind passes `data.inventory`. The builder renames the classes if the new names are clearer. The slot order,
  the gear slots and the quick move rules stay.
- `WolfChest.open` picks the menu by `WolfChestKind`. `COPPER` uses the 27 slot menus. The `stillValid` rule is the rule
  of the plain chest menu: owner, alive, 8 blocks.
- `OpenWolfGuiPayload` accepts kind 2. The client opens the screen of the ender layout for kinds 1 and 2. The screen
  uses the texture `wolf_ender_chest.png` for both kinds and the same button sprites. No new GUI art is needed.
- The indicator slot of the plain menu (slot 26) shows the copper chest item of the right step.
- The title is the wolf name.
- The payload id changes again, as in the ender pull request, so a client with an older version gets the plain menu.

### 6. Render

- `ChestPayload` carries `chestVariant` and `weathering` (a `CopperWeatheringStage`, sent as a varint from 0 to 3, 0 for
  the other variants).
- `LayerExtras` and `ChestLayer` pick the texture by variant and weathering stage.
- A vanilla client: datagen writes 4 pairs of item models, `wolf_copper_chest_left` and `_right`, and the same for
  `exposed`, `weathered` and `oxidized`. `DisplayRig` picks the pair by `CopperWeatheringStage`. The builder follows the
  way that the ender chest models use the item atlas.
- The 4 textures are 16 by 32 pixels, with the UV layout of `chest.png`:
  - `textures/entity/wolf/copper_chest.png`
  - `textures/entity/wolf/exposed_copper_chest.png`
  - `textures/entity/wolf/weathered_copper_chest.png`
  - `textures/entity/wolf/oxidized_copper_chest.png`
- The user makes the textures. The builder puts them in `src/main/resources/assets`. If they do not exist when the work
  starts, the builder makes placeholders by a color shift of `chest.png` and marks them as placeholders in the pull
  request.

### 7. The Mangudai weapon is the main hand item

This reverses the "Main hand rule" of `2026-12-02-mangudai-enchantment.md` and the chest search of
`2026-12-02-mangudai-design.md`.

- The source of the rider is the item in the main hand, if it has the enchantment `wolfarmor:mangudai`. The kinds stay
  bow, crossbow, spear and trident. The chest is no longer searched for a weapon.
- `Mangudai.armed` goes away. An enchanted main hand item gives a rider and does not stop it.
- The main hand slot of `WolfMenu` and `PlainWolfMenu` accepts every bow and crossbow. The code that moves a launcher
  from a hand to the chest at load and at menu open goes away. Shift click may put a launcher in the main hand.
- The rider rules of presence stay (adult, standing, no shield, no passenger, option on). One more rule applies. The
  rider is away while a meal swaps the main hand (`data.swapped`), because the weapon is in the stash.
- `MangudaiState.slot` no longer names a chest slot. The state records only the kind. The builder updates the state, the
  sync payload and `ClientMangudaiStore`.
- A copper chest or an ender chest does not change the rider. A spear or a trident rider needs no ammo, so it works on
  any wolf. A bow or a crossbow rider needs ammo from section 8.

Render:

- A bow or a crossbow in the main hand always shows on the back, with or without the enchantment, because it has no
  mouth model. A spear or a trident with the Mangudai enchantment shows on the back. A spear or a trident without the
  enchantment shows in the mouth, as now. A sword, an axe or another item in the main hand shows in the mouth as now.
- A Mangudai item uses the back placement of the slung item and not the placement of the main hand. A bow or a crossbow
  uses `WolfPlacement.slung`. A spear or a trident uses `WolfPlacement.slungPolearm`. A wolf with a Mangudai item in the
  main hand and no rider (sitting, shield, meal or pup rules) shows the item there.
- Only the render changes. The attribute modifiers of the main hand item still apply, so the damage of the wolf stays as
  it is now.
- While the rider exists, the rider holds the item and the back shows nothing for it, as now.
- `WolfDisplay.of` takes the slung item from the main hand first and then from the plain chest, as the chest order is
  now. The hand entries no longer skip the slung rule. `DisplayRig` and `WolfRendererMixin` lose the mouth case for a
  bow, a crossbow and an enchanted spear or trident.

### 8. Ammo in the off hand and the quiver

- A new item tag `wolfarmor:offhand_projectiles` lists `arrow`, `spectral_arrow`, `tipped_arrow` and `firework_rocket`.
  Datagen writes it. A data pack may add items.
- The off hand slot accepts a shield, a totem and an item of this tag. The slot holds one stack, so a wolf has a shield,
  a totem or ammo in the off hand. A wolf with a shield has no ammo in the off hand, and the rider goes away, as now.
- Ammo order for a shot: first the off hand stack, if the weapon accepts it. Then the first fitting stack of the plain
  chest. The chest of a copper or an ender wolf is never a source (`data.carried()`).
- `MangudaiAmmo.find` and `draw` take the location of the ammo. The location is the off hand or a plain chest slot.
  A shot takes 1 projectile from the stack. Infinity, Multishot and the free copies work as now.
- A bow accepts arrows only. A crossbow accepts arrows and rockets. An off hand rocket does not feed a bow, so the code
  then checks the plain chest.
- The off hand ammo changes the slot rules in `WolfMenu.fitsOffhand`, the shift click, the empty slot icon and the plain
  menu. A shift click of ammo goes to the off hand if the slot is empty and the item fits, and else to the chest.
- Ammo shows as a quiver on the wolf. The user made the model and the textures.
  - `src/main/resources/models/quiver_generic_model.bbmodel` is the source of the layout.
  - `BbModel` reads the file, and `QuiverParts` makes the table of parts.
  - A cube outside of all groups is a box, such as the quiver body or the strap.
  - Each group whose name starts with `arrow` is one arrow. A model has 1 to 64 of them.
  - The cubes of an arrow are planes. The name of a plane starts with `shaft`, `tip` or `back`.
  - The quiver uses `textures/entity/wolf/quiver.png`. The arrows use the vanilla arrow textures.
  - A model that breaks a rule stops the build with a message that names the rule.
- A client with the mod draws the quiver with the layer `QuiverLayer` and the model `QuiverModel`. The layer follows
  the body of the wolf.
- A client without the mod sees an item display. `QuiverModelProvider` writes its item models with `QuiverJson`.
- The ammo count is the sum of the stack sizes of all items of
  `wolfarmor:offhand_projectiles` in the off hand and in the plain chest.
- The ammo count sets the number of arrow groups that the quiver shows:
  - 1 or more ammo shows the first group.
  - The other groups turn on at even steps along a stack.
  - The stack size is the max stack size of the first arrow stack that the quiver counts. A rocket stack sets it only
    if no arrow is there.
  - The last group turns on before a full stack, unless the number of groups is the stack size or more.
  - With 6 groups and a stack of 64, the steps are 1, 11, 22, 33, 43 and 54.
- The groups turn on in the order of the numbers in their names.
- A copper chest or an ender chest never counts or shows a quiver, because the wolf does not use their items.
- A shield hides the quiver, because it clips into it.
- A Mangudai rider moves the quiver. The model animation `when_rider` sets the new pose.
- Rockets count as ammo for the number of arrows.
- Without a shield, the quiver shows if the ammo count is 1 or more. If the count is 0, the quiver shows
  empty only if the main hand holds a bow or a crossbow. Otherwise, no quiver shows.
- The layer reads a state from the synced wolf data: hidden, or the number of arrow groups to show. The server
  recomputes the state when the off hand, the plain chest or the main hand changes.

### 9. The chest charm ends

- `WolfDisplay.charmSource` no longer reads the chest. It reads the off hand and the main hand as now.
- A totem or a charm in the plain chest does not show on the wolf and does not save the wolf from death.
- A save with a charm in the chest keeps the item in the chest. No migration runs.
- The tag `wolfarmor:charms` stays. The off hand and the main hand use it.

### 10. Changes to earlier specs

The builder updates these documents in the same change, so the code and the text agree:

- `2026-12-02-mangudai-enchantment.md`: "Main hand rule", "When the rider appears" and the ammo table.
- `2026-12-02-mangudai-design.md`: the source search and `armed`.
- `2026-12-03-mangudai-poses.md`: any text about a chest source.
- `2026-12-01-wolfarmor-fabric-design.md`: the charm and the off hand slot, if the text names the chest.
- `2026-12-04-ender-chest-wolves.md`: the Mangudai interaction (an ender wolf now can have a rider).

## Approaches

| Approach   | Description                                                                                               | Trade-off                                                                                                                                   |
|------------|-----------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| A          | A mixin in `TransportItemsBetweenContainers` so that its search, range check and open code accept a wolf. | The behavior keeps queueing and memory. The record and the checks assume a block in about 8 places. Each game update may break it. Refused. |
| B (picked) | A new behavior `PickUpFromWolf`, added by one thin mixin. The vanilla behavior delivers the item.         | One injection point. The behavior has its own queue and memory, about 150 lines.                                                            |
| C          | A hidden copper chest block that follows the wolf.                                                        | It changes the world and the chunk data, and it fails when the wolf moves. Refused.                                                         |

The user picked B and added the rule of section 3: a wolf does not display or use the items of the copper chest.

## Calls of the author

The conversation did not settle these points. Each one may change.

- A golem visits a wolf that has at least one item. Vanilla visits empty chests too.
- A waxed copper chest attaches and looks like the unwaxed step.
- The copper chest reuses the ender GUI texture and the ender button sprites.
- A golem does not make the wolf stand up or sit. The wolf stays as it is.
- The names of the options `copperChests` and `golemPickup`.
- A bow or a crossbow in the main hand shows on the back. A spear or a trident shows on the back only with the
  enchantment.
- The chest charm ends. The off hand and the main hand still give a charm. The user said "from the base wolf chest".
- The off hand holds one stack, so a quiver, a shield and a totem exclude each other.
- The off hand ammo comes before the plain chest ammo.
- The rider is away during a meal, because the main hand holds the food.
- The weapons and the tools in the plain chest still show on the back and at the sides. Only the rider and the charm
  stop reading the chest.
- The tag `offhand_projectiles` has 4 items.

## Risks

- The injection point in `CopperGolemAi` may change in a new game version. The behavior list is built in a static
  method. The builder checks the mixin with a test that builds a golem brain.
- A golem and a player act on the wolf container at the same time. The claim and the `isOpen` check prevent it. A test
  must open the menu while a golem has a claim.
- A change of `WolfInventory.SIZE` must not break the old saves. The rider state no longer holds a slot (section 7).
- An old wolf with a bow in the main hand cannot exist, so no hand migration is needed. An old wolf with a Mangudai
  weapon in the chest loses its rider until the owner moves the weapon to the main hand. The owner may not expect this.
- The off hand now serves 4 uses. The slot hint icon and the shift click order need care.
- The main hand meal swap and the rider share the main hand. A test must cover a meal during a shot.
- The golem path to a sitting wolf may fail where a block has a collision shape. The vanilla code uses the shape of the
  block. The behavior uses the bounding box of the wolf.

## Tests

- JUnit: `WolfChestKind.of` and `CopperStep.of` for the 8 copper chest items, the plain chest, the trapped chest, the
  ender chest and an empty stack.
- JUnit: `WolfInventory` has 27 slots for `COPPER` and 12 for `PLAIN`. A save of 12 slots loads.
- JUnit: `WolfData.carried()` is empty for `COPPER` and `ENDER`, and is the inventory for `PLAIN`.
- JUnit: the source scan of section 3.
- JUnit: auto eat, the chest ammo, the slung item and the side tools find no item in the copper chest.
- JUnit: the main hand slot accepts a bow and a crossbow. The off hand slot accepts the tag items, a shield and a totem.
- JUnit: `Mangudai.find` returns the main hand item only. A weapon in the chest gives no rider.
- JUnit: the ammo order. Off hand first, then the plain chest. A copper or an ender wolf uses the off hand only.
- JUnit: `WolfDisplay.charmSource` ignores a totem in the chest.
- JUnit: the back rule. A main hand bow and crossbow go to the back. A spear and a trident go to the back with the
  enchantment and to the mouth without it.
- JUnit: the codec round trip of `WolfChestPayload` and `OpenWolfGuiPayload` with kind 2 and every step.
- JUnit: the layout of the plain menu for a copper wolf has 54 cells and the same cells as the ender wolf.
- Game test: a player attaches each of the 8 items. The kind is `COPPER` and the step is right. A non-owner cannot.
- Game test: the owner opens the wolf, moves items in and out, closes the menu and the items stay in the wolf.
- Game test: the plain client path gets a `generic_9x6` menu with the 27 slots of the wolf in rows 3 to 5.
- Game test: the remove action and the death drop return the chest item and all items.
- Game test: a golem and a sitting wolf with items. The golem picks up 16 items of the first stack and delivers them to
  a chest. A standing wolf, an empty wolf, a wolf with an open menu and `golemPickup` false get no visit.
- Game test: 2 golems and 1 wolf. Only 1 golem has the claim at a time. No item is lost or copied.
- Game test: a wolf with a copper chest, food in the chest and low health does not eat. It shows no slung item from the
  chest.
- Game test: a wolf with an enchanted trident in the main hand and an ender chest has a rider. A wolf with an enchanted
  bow in the main hand and arrows only in the ender chest has no rider. With arrows in the off hand it has one, and a
  shot takes 1 arrow from the off hand.
- Game test: a wolf with a totem in the chest is not saved from death. A wolf with a totem in the off hand is.
- Client game test: the quiver, the main hand weapon on the back and a screenshot of the rider with a main hand bow.
- Game test: the weathering step of the chest item does not change over a long time, with the wolf in rain.
- Client game test: the 4 steps of the layer on a wolf, a screenshot of the screen at the gui scales 1 and 2.
- Datagen: the tag `wolf_chests` has the 8 items, and the 4 model pairs exist.

## Decided by the user

- A golem visits a sitting wolf only. A standing or walking wolf is not a target.
- The chest makes no sound at the wolf. The golem animation and the golem sound are the only feedback.
- A wolf is never a destination for a golem. This matches vanilla, where a copper chest is a source only.
- Client game tests use the default window size. The screen screenshots cover the gui scales 1 and 2 only.

## Open questions

None.
