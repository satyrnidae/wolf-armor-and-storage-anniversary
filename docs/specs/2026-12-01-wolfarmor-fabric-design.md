# Wolf Armor and Storage, Fabric mod design

One Fabric mod for Minecraft 26.3. It replaces the datapack prototype in `wolfarmor-dp` and its client-only mod.
The mod is required on the server and optional on a client. It follows `piston-block-entities` and `spiders-fabric`.

## Rules

- The mod registers no block, item, entity or menu type. A vanilla client can join.
- Item definitions come from data generation: `custom_data`, `item_model`, `equippable` and recipes.
- The mod ships a built-in datapack and a built-in resource pack. The same assets are also a standalone zip.
- Mixins stay thin. Each mixin calls a plain class that JUnit can test.
- Fabric API is required, for `ServerPlayNetworking.canSend` and the built-in packs.

## Wolf state

A mixin on `Wolf` adds a `WolfInventory` of 9 slots and the chest and weapon flags. The wolf saves them.
On load, the mod reads the old `data.wolfarmor.inventory` of the prototype and moves it to the new field.
Slots 9 to 26 of an old chest drop at the wolf.

## Chest access

1. A use-entity event gives the exact wolf. The event checks owner, adult and sneaking. Pups are refused.
2. The server opens `generic_9x1` with the wolf name as the title. The container is the wolf inventory.
3. The wolf sits while the menu is open. `stillValid` fails if the wolf dies or is out of reach.
4. A player with the mod first gets `OpenWolfGuiPayload`. A client mixin then replaces the screen with `WolfScreen`.
   `WolfMenu` keeps the slot order of the plain menu and adds body armor and weapon slots after it.

## Names for vanilla clients

- The real `CustomName` is never changed.
- A mixin on `ServerCommonPacketListenerImpl.send` rewrites the name in entity data packets, including bundles.
  The rewrite applies only to a player without the mod.
- The name ends with the chest sprite and then the weapon sprite. Both are text objects from the items atlas.
- The server resends the name data when the chest or the weapon changes.
- If hunger is enabled, phase 7 adds a third part at the end: `<number>x` and the hunger sprite from the gui atlas.
  A client with the mod does not get it. It reads the hunger of the wolf from a payload.
- A wolf that carries something shows its name tag, as the prototype does.

## Packaging

- `./gradlew runDatagen` writes the data pack and the asset JSON to `src/generated/resources`. The folder is committed,
  so a normal build does not run Minecraft.
- Fabric loads `data/` and `assets/` of the jar as an always-on mod pack. No registration call is needed.
- `./gradlew resourcePackZip` zips both `assets/` folders and `src/pack/resourcepack/pack.mcmeta` into the standalone
  pack.
- The howl audio is committed in `src/main/resources/assets`. Data generation does not read the launcher asset store.

## Phases

1. Skeleton, payload, `WolfInventory`. Done.
2. `Wolf` mixin and persistence, menu and container. Done.
3. Attach, remove, death drop, weapon, old data migration. Done.
4. Name rewrite. Done.
5. Datapack and asset move, standalone pack. Done.
6. Client screen and render layers, from `wolfarmor-dp/client`. Done.
7. Wolf hunger and improved auto eat. Done.
8. Replace mc-build and the Node scripts with data generation inside Minecraft. Built, not run in game.
9. Off hand items: totem of undying and shield. Built, not run in game.
10. Grant the advancements by action, not by a timer. Built, not run in game.
11. Port the legacy wolf menu. Built, not run in game.

## Legacy menu

Phase 11 replaces the stand-in art of `WolfScreen` with the menu of the 1.12.2 mod. The source is the `1.12.2` branch
of `D:\satyrnidae\minecraft\mods\wolf-armor-and-storage-1.12.2`. The files to read are `GuiWolfInventory.java` and
`ContainerWolfInventory.java`.

- Art: copy `wolf.png` from `src/main/resources/assets/wolfarmor/textures/gui/` of that repo into
  `src/main/resources/assets/wolfarmor/textures/gui/`. The files are hand made, not generated. The texture is 256x256.
  `WolfScreen` draws it with the 26.3 `GuiGraphicsExtractor`.
- Regions of `wolf.png` (x, y, width, height):
  - Background: 0, 0, 176, 169.
  - Empty slot lining: 176, 72, 18, 18. Draw it under the armor slot when the wolf wears armor, and under each chest
    slot when the wolf has a chest.
  - Empty chest background tiles: 3 by 3 tiles of 18 by 18 from 176, 0. A tile depends on the position of a slot in
    the grid (corner, edge, middle). Draw them when the wolf has no chest.
  - Remove chest button: 194, 72, 18, 18, and the hover state 212, 72, 18, 18. It sits at 7, 35. A click sends the
    remove chest request and closes the screen.
  - Stats strip, 0, 169, 176, 10, and bottom edge, 0, 165, 176, 4. See "Stats" below.
- Slots, in pixels from the top left of the background:
  - Body armor: 8, 18. The legacy armor slot accepts armor only.
  - Chest: the 1.12.2 grid has 5 columns and 3 rows at most. The first slot is at
    `(79 + (5 - columns) * 9 + 1, 17 + (3 - rows) * 9 + 1)`, and slots are 18 pixels apart. This mod has 9 slots, so
    it uses 3 columns and 3 rows. The first slot is at 98, 18.
  - Player inventory at 8, 84 and the hotbar at 8, 142. Inventory label at 8, 73. Title at 8, 6.
  - Weapon and off hand (phase 9): the 1.12.2 art has no slot for them. Draw 2 new slots into the art below the armor
    slot, at 8, 36 and 8, 54. The remove chest button is at 7, 35, so move it to the right edge of the armor column,
    or move it to 26, 18. Open: the final positions. The new texture regions go in the new `wolf.png`.
- Wolf view: `GuiInventory.drawEntityOnScreen` with the wolf at 52, 62 and scale 30. The render area is 31, 28,
  54 by 54. The wolf looks at the mouse. In 26.3 use `InventoryScreen.extractEntityInInventoryFollowsMouse`, or the
  current equivalent. The code of 26.3 decides.
- Stats: when the server option is on, the screen shows health and armor below the menu, and hunger at the right
  edge when phase 7 hunger is on. The 1.12.2 mod draws these with `WolfRenderHelper`. Port the draw code. The sprites
  are the vanilla gui sprites. Open: whether the stats option stays, or the stats are always on.
- Not ported: the ender chest, `wolf_ender_chest.png` and its code. The ender chest is out of scope. Also not
  ported: the 1.12.2 `ContainerWolfInventory` logic, the 5 by 3 chest sizes, and the config class. This mod keeps
  `WolfMenu`.

### As built

The art was migrated by hand and differs from the plan above. The code and the files win.

- Background: `textures/gui/container/wolf.png`, region 0, 0, 176, 169. It has the armor slot frame at 7, 17, the wolf
  view box at 26, 18 (54 by 54) and the player slots.
- Sprites in `textures/gui/sprites/container`: `slot/wolf_armor` (empty armor icon), `wolf/chest_button`,
  `chest_button_highlighted`, `chest_button_selected`, and `wolf/chest_background` (72 by 72, tiles of 18).
- Gear slots, one column at x 8: armor 18, weapon 36, off hand 54. The weapon and off hand slots reuse the armor slot
  frame. The empty off hand icon is the vanilla shield sprite.
- Chest: 3 by 3 slots from 98, 18. Without a chest the slots are inactive and the screen draws one empty outline of 54
  by 54 pixels, the part of `chest_background` from 18, 18. The health bar is centered. The player inventory is at 8, 84
  and the hotbar at 8, 142.
- Remove chest button: 152, 54, 16 by 16. A press sends `RemoveChestPayload`. The server checks the open menu, the
  owner and the chest, drops the contents and one chest, and closes the menu.
- Wolf view: `InventoryScreen.extractEntityInInventoryFollowsMouse` in the box above.
- A player with the mod opens the menu with sneak and an empty hand also when the wolf has no chest.
- Stats strip below the menu: a heart row has 10 hearts, and a heart is 4 health points. The mod has the sprites for a
  quarter and three quarters of a heart. Without armor: the hearts, a gap, and the hunger if it is on. With armor and
  hunger: the armor on a row above, then the hearts and the hunger. With armor and no hunger: the hearts, a gap, and
  the armor, which fills from the right and uses `armor_half_reversed` for a half.

## Off hand items

Phase 9 adds an off hand slot. The slot holds a totem of undying or a shield. The slot is the off hand of the wolf.

Later changes: the slot also holds a charm and one stack of ammo (`wolfarmor:offhand_projectiles`), see
`2026-12-04-copper-chest-wolves.md`. A charm or a totem works from the off hand or the main hand only. A totem or a
charm in the chest does not show on the wolf and does not save it.

- Slot: `WolfGearContainer` gets a third slot over `EquipmentSlot.OFFHAND`. `WolfMenu` and `WolfScreen` get a slot
  for it. The slot accepts a stack with the `minecraft:death_protection` component or the `minecraft:blocks_attacks`
  component. The server checks the components, not item ids, so a modded item with the same component also works.
- Drop: the death drop and the chest removal return the off hand item. The drop chance is 1.0, as for the weapon.
- Render: a layer draws the off hand item on the back of the wolf. A shield lies flat on the back. A totem sits on the
  back. Players with the mod see it. Vanilla clients see no model, but see a name sprite (see below).
- Name: the vanilla client name gets the sprite of the off hand item after the weapon sprite. Same rule as the weapon:
  `<namespace>:item/<path>` from the `minecraft:items` atlas. `NameSync` resends the name data when the item changes.
  A shield has no sprite in that atlas, so an item with `blocks_attacks` shows `mob_effect/resistance` from the `gui`
  atlas.
- Shield: damage that comes from behind the wolf is blocked. "Behind" is the half plane that is opposite to the body
  direction of the wolf (the attack angle to the body yaw is more than 90 degrees). The shield uses the
  `minecraft:blocks_attacks` data of the stack: damage reduction, item damage and block sound. A shield does not block
  damage from the front. The back position is the reason.
- Totem: the vanilla totem check of `LivingEntity` reads both hands, and the off hand of the wolf is one of them.
  `LivingEntityMixin` also uses the charm of a hand if it has death protection. The wolf survives with 1 health, the
  stack is consumed, and the effects of the component apply. The wolf gets the same effects as a player. A totem in the
  main hand also works. The sound and particles play for all clients.
- Shield: `LivingEntityMixin` injects into `applyItemBlocking`. `WolfShield` does the work. The shield loses
  durability by the `item_damage` rule, and it plays its block sound. The disable-by-axe rule does not apply.
- Drop chance: the slots use 2.0, which marks the item as kept, so it drops on every death. A chance of 1.0 drops
  the item only if a player kills the wolf. The weapon slot uses 2.0 as well.
- Open: the exact back pose of each item, found by the dev client. The menu positions of the new slot are a stand-in.

## Advancements by action

Phase 8 granted `armor_up` and `wolf_pack` from a once per second check. Phase 10 grants them at the action instead.

- `armor_up`: `LivingEntityMixin` injects into `onEquipItem`. If a wolf gets a stack with the `wolfarmor_item` custom
  data key in the body slot, `WolfAdvancements.onEquip` awards the owner. The menu slot, a vanilla equip and a command
  all reach this method.
- `wolf_pack`: `WolfActions.attachChest` calls `WolfAdvancements.onChest`.
- The timer check is removed. A wolf that is already armed or has a chest from before gets no award until it is armed or
  chested again. The owner must be online.

- Main hand: a shield or a totem in the main hand works and renders as in the off hand. The mouth layer does not draw
  it. `WolfGear` finds the slot, the off hand first. A shield in the main hand blocks, and the name shows its sprite.
- Shift click, in order: wolf armor to the armor slot. A shield or a totem to the off hand slot, then the main hand
  slot, then the chest. Ammo goes to the off hand slot if it is empty, else the chest. A bow, a crossbow or an item of
  the tag `wolfarmor:equipment/main_hand` goes to the main hand slot if it is empty, else the chest. Food goes to the
  chest.

## Data generation

Phase 8 removed `datapack/`. The Fabric data generation API writes the data and assets.

- A `runDatagen` Gradle task writes to `src/generated/resources`. The jar includes that folder. The folder is committed.
- Providers: recipes, loot tables, item tags, advancements, item model definitions, item models, equipment assets,
  sounds, and `en_us` lang. `tiers.js` becomes a Java table that the providers read.
- Hand made files stay in `src/main/resources`: textures and the howl audio.
- A `.mcfunction` file cannot be generated. The functions of the data pack become Java instead: the netherite
  upgrade fix-up, the armor and chest advancements, the dungeon loot, and the full moon howl.
- The smithing hammer and the hammer upgrade recipes of copper, iron, gold and diamond are removed. The hammer was a
  test for another pack.
- Netherite upgrade: `SmithingMenuMixin` calls `NetheriteUpgrade` after the menu computes the result. It replaces the
  fix-up advancement, function and item modifier.
- Loot: `DungeonLoot` adds a pool to `chests/simple_dungeon` with a loot table event. The raycast is gone.
- Howl: `WolfHowl` runs from the wolf tick, once per second. The advancements are in phase 10.
- The `give/<tier>` functions are still generated as `.mcfunction`, because commands need them.
- Standalone resource pack: the zip task reads `src/generated/resources/assets` and `src/main/resources/assets`.
- Open: the provider still emits the netherite smithing override. Java may handle the vanilla result instead.

## Hunger and auto eat

Phase 7 ports both from the legacy mod, `wolf-armor-and-storage-legacy`.

- Hunger: `EntityFoodData` of the legacy mod holds food level, saturation and exhaustion. A mixin on `Wolf` holds it,
  saves it with the other wolf state, and adds exhaustion for actions.
- Auto eat: the prototype heals a wolf from the first `#minecraft:wolf_food` stack in the chest. Phase 7 reads the
  inventory directly and feeds the hunger data, with the eat sound and the item particles at the mouth.
- Config: the `common` section of `config/wolfarmor.yaml` (JSON until `2026-12-04-yaml-config.md`) has `hunger` (default
  true), `auto_eat` (default true) and `starvation` (default false). When `hunger` is off, a wolf has no hunger state,
  food heals the wolf directly, and its name has no hunger part. When `auto_eat` is off, a wolf does not eat from the
  chest.
- Name: the vanilla client name ends with `<number>x` and the hunger sprite `hud/food_full` from the `gui` atlas,
  after the chest and weapon sprites. The number is the food level in drumsticks, rounded up (food level 0 to 20 gives
  0 to 10). The server resends the name data when the number changes. A tamed wolf always shows the hunger part.
- Built: `WolfHunger` (port of `CreatureFoodStats`), `WolfHungerTick`, `WolfAutoEat`, `WolfConfig`. Exhaustion comes
  from damage, jumps, sprinting, swimming, and the hunger effect. The saturation effect adds food. A starved wolf
  loses 1 health every 80 ticks, down to 4 hearts, or to 0 if `starvation` is true. Any player can feed food to a
  tamed wolf that needs food. The vanilla heal handles a wolf that does not need food.
- Healing: with hunger on, a wolf heals as a player does. With a food level of 20 and saturation, it heals every
  10 ticks and spends saturation. With a food level of 18 or more, it heals 1 health every 80 ticks. Eating and hand
  feeding add food and saturation and do not heal directly. A hurt wolf with a full food level still eats and gets
  saturation. With hunger off, eating heals the wolf by the nutrition value, and hand feeding uses the vanilla heal.
- Auto eat choice, hunger on: the wolf eats if it misses 2 or more food points, or if it is hurt and has less than
  1 saturation. No food is too big, because extra nutrition only caps at 20. The wolf picks the food closest to the
  missing food points. With hunger off, the wolf skips food that heals more than its damage.
- Full wolf, hunger on: a wolf with food level 20 refuses food unless the `minecraft:food` component has
  `can_always_eat`, as a player does. This holds for auto eat and for hand feeding. A full wolf that is hurt gets no
  vanilla heal from hand feeding. `WolfActions.breed` runs the breed and pup growth handling of `Animal` for it. A
  full wolf that is not hurt gets the vanilla handling.
- Eat display: while a wolf eats, the food is in its real main hand, so every client shows it. The main hand item
  waits in `WolfData.stash`, and the wolf saves the stash and a `swapped` flag. The meal ends in 5 ways: the meal
  finishes, auto eat or the chest goes away, a player opens the menu or takes the weapon, the wolf dies, or the wolf
  loads with `swapped` set. Each of them gives the main hand item back. The weapon slot of the menu accepts a bow, a
  crossbow or an item of the tag `wolfarmor:equipment/main_hand`. A wolf with an open menu does not start a meal.
- Danger: a wolf does not start a meal, and it ends a meal without eating, if it has an attack target, a mob hurt it in
  the last 5 seconds, or a hostile mob (`Enemy`) is within 8 blocks. The food stays in the chest. The wolf waits 2
  seconds before it tries again. The check runs every 10 ticks before a meal and every 4 ticks during a meal.
- Eat name: the weapon sprite of the name is the main hand item, so it is the food sprite while the wolf eats.
  `NameSync` resends the name at the start and the end of each meal. A client with the mod never gets a rewritten name,
  so it shows no name tag or sprites. An unnamed wolf shows the type name "Wolf" with the sprites to a client without
  the mod.
- Eat particles: `WolfAutoEat.particle` uses the position and velocity code of the 1.12.2 `WolfEatMessage`.
- Whine: a tamed wolf with food level 6 or less plays the whine sound of its sound set, with a 1 in 200 chance per tick.
- Attack: a successful attack of a tamed wolf adds 0.1 exhaustion (`MobMixin`).
- Not ported: the `heal` level of the legacy option (hunger on or off replaces the three levels).
- Open: the unit of the name number. Drumsticks is the current choice. Food points is a one line change in
  `WolfHunger.drumsticks`.

## Not verified

- The standalone resource pack in a vanilla client. The jar pack loads in the dev server.
- The vanilla client accepting a per-player menu choice.
