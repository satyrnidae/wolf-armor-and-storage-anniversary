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
- A wolf that carries something shows its name tag, as the prototype does.

## Packaging

- `src/main/resources/data` is the datapack. mc-build writes it from the prototype sources.
- `src/main/resources/assets` is the resource pack. `./gradlew resourcePackZip` makes the standalone zip.
- The build script of the prototype moves from Python to Node.

## Phases

1. Skeleton, payload, `WolfInventory`. Done.
2. `Wolf` mixin and persistence, menu and container.
3. Attach, remove, death drop, weapon, old data migration.
4. Name rewrite.
5. Datapack and asset move, standalone pack.
6. Client screen and render layers, from `wolfarmor-dp/client`.

## Not verified

- The 26.3 Fabric API call for a built-in resource pack.
- The vanilla client accepting a per-player menu choice.
