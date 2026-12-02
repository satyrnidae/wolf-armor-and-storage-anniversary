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

- `datapack/` is the mc-build project. `npm run build` there runs `mcb build`, writes the asset JSON, and copies the
  data pack into `src/main/resources/data`. Both generated trees are committed, so Gradle needs no Node.
- Fabric loads `data/` and `assets/` of the jar as an always-on mod pack. No registration call is needed.
- `./gradlew resourcePackZip` zips `assets/` and `src/pack/resourcepack/pack.mcmeta` into the standalone pack.
- The Python asset script is now `datapack/scripts/build_assets.js`. The howl audio is committed, so the script does
  not read the launcher asset store.
- The howl datapack code moved over unchanged, because its sounds are in the assets.

## Phases

1. Skeleton, payload, `WolfInventory`. Done.
2. `Wolf` mixin and persistence, menu and container. Done.
3. Attach, remove, death drop, weapon, old data migration. Done.
4. Name rewrite. Done.
5. Datapack and asset move, standalone pack. Built, not committed.
6. Client screen and render layers, from `wolfarmor-dp/client`.
7. Wolf hunger and improved auto eat.
8. Replace mc-build and the Node scripts with data generation inside Minecraft.

## Data generation

Phase 8 removes `datapack/`. The Fabric data generation API writes the data and assets at build time.

- A `runDatagen` Gradle task writes to `src/generated/resources`. The jar includes that folder. The folder is committed.
- Providers: recipes, loot tables, item tags, advancements, item model definitions, item models, equipment assets,
  sounds, and `en_us` lang. `tiers.js` becomes a Java table that the providers read.
- Hand made files stay in `src/main/resources`: textures and the howl audio.
- A `.mcfunction` file cannot be generated. The functions of the data pack become Java instead: the smithing hammer
  wear and the upgrade fix-up, the armor and chest advancements, the dungeon loot, and the full moon howl.
- Hammer and upgrade: a Java check runs when a player takes a smithing result. It replaces the 16 hammer
  advancements and the stand-in marker flow, and it can read the real components of the template.
- Loot: a loot table event adds the dungeon loot. The raycast that finds the chest goes away.
- Standalone resource pack: the zip task reads `src/generated/resources/assets` and `src/main/resources/assets`.
- Open: the netherite route overrides a vanilla recipe. The provider can emit the same override, or Java can handle
  the vanilla smithing result and drop the override.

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

- The standalone resource pack in a vanilla client. The jar pack loads in the dev server.
- The vanilla client accepting a per-player menu choice.
