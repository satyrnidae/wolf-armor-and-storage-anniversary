# Wolf Armor and Storage, Fabric mod design

One Fabric mod for Minecraft 26.3. It replaces the datapack prototype in `wolfarmor-dp` and its client-only mod.
The mod is required on the server and optional on a client. It follows `piston-block-entities` and `spiders-fabric`.

## Rules

- The mod registers no block, item, entity or menu type. A vanilla client can join.
- Item definitions stay in the datapack: `custom_data`, `item_model`, `equippable`, recipes, smithing, hammer.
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

- `src/main/resources/data` is the datapack. mc-build writes it from the prototype sources.
- `src/main/resources/assets` is the resource pack. `./gradlew resourcePackZip` makes the standalone zip.
- The build script of the prototype moves from Python to Node.

## Phases

1. Skeleton, payload, `WolfInventory`. Done.
2. `Wolf` mixin and persistence, menu and container. Done.
3. Attach, remove, death drop, weapon, old data migration. Built, not committed.
4. Name rewrite.
5. Datapack and asset move, standalone pack.
6. Client screen and render layers, from `wolfarmor-dp/client`.
7. Wolf hunger and improved auto eat.

## Hunger and auto eat

Phase 7 ports both from the legacy mod, `wolf-armor-and-storage-legacy`.

- Hunger: `EntityFoodData` of the legacy mod holds food level, saturation and exhaustion. A mixin on `Wolf` holds it,
  saves it with the other wolf state, and adds exhaustion for actions.
- Auto eat: the prototype heals a wolf from the first `#wolfarmor:wolf_food` stack in the chest. Phase 7 reads the
  inventory directly and feeds the hunger data, with the eat sound and the item particles at the mouth.
- Config: a server option turns hunger on or off. It is on by default. When it is off, a wolf has no hunger state,
  does not eat on its own, and its name has no hunger part.
- Name: the vanilla client name ends with `<number>x` and the hunger sprite, after the chest and weapon sprites.
  The server resends the name data when the number changes. The number is the food level; the unit of that
  number is open, see below.
- Open: the unit of the name number, drumsticks or food points. Also the legacy rules for when a wolf eats and what hunger does to health and speed. The legacy code decides.

## Not verified

- The 26.3 Fabric API call for a built-in resource pack.
- The vanilla client accepting a per-player menu choice.
