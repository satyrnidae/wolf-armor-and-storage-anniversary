# Multi-loader: Fabric and NeoForge from one code base

Status: draft. Scope: Gradle layout, a small platform layer, 2 loader modules, mixins, network, datagen, metadata.
Related specs: `2026-12-04-gametests.md` and `2026-12-04-github-actions.md`.

## Goal

The mod runs on Fabric and on NeoForge for Minecraft 26.3, from one code base.

- The 2 loaders share all game logic, all mixins that the game classes allow, all payloads and all data.
- A Fabric client can join a NeoForge server, and a NeoForge client can join a Fabric server. A vanilla client can join
  both, as now.
- The server needs the mod. The client stays optional on both loaders.

## Rules

- The mod registers nothing in a game registry. This rule holds on both loaders.
- A loader module holds only code that calls a loader API. Everything else is in `common`.
- Mixins stay thin. The decisions live in plain classes.
- Datagen output is shared. Do not edit `src/generated/resources`.

## Now

The project is 1 Fabric Loom module with 97 main source files. Check by `grep` on the imports of `net.fabricmc`.

- 24 files import a Fabric class. 17 of them are the client and network code.
- The Fabric API calls are:
  - Networking: `PayloadTypeRegistry`, `ServerPlayNetworking`, `ClientPlayNetworking`, `PlayerLookup`,
    `EntityTrackingEvents`, `ClientPlayConnectionEvents`.
  - Events: `UseEntityCallback`, `LootTableEvents`, `CreativeModeTabEvents`, `ClientEntityEvents`.
  - Rendering: `FabricRenderState` and `RenderStateDataKey` (9 uses), `LivingEntityRenderLayerRegistrationCallback`.
  - Other: `FabricLoader.getConfigDir`, the datagen entrypoint, `ModInitializer`, `ClientModInitializer`.
- The 9 mixins and 2 client mixins target only vanilla classes.
- The payload records and codecs (7) use only vanilla classes.
- 9 JUnit tests exist. None needs a loader.

## Facts of the loaders

The facts come from the public templates and docs. They were not run in this project.

- Minecraft 26.1 and later ship unobfuscated. No mappings and no remapping are needed. Loom for Fabric runs without a
  mapping step. NeoForge for 26.x uses ModDevGradle.
- The template of jaredlll08 (branch `26.1.2`) uses 3 Gradle modules: `common`, `fabric` and `neoforge`. The `common`
  module compiles against vanilla only. Each loader module takes the `common` sources and builds 1 jar. Only the 2
  loader jars are published.
- NeoForge registers payloads in `RegisterPayloadHandlersEvent`. A registrar can mark a payload as optional. The builder
  must check the name and the 26.3 behavior.
- Fabric Loom is `net.fabricmc.fabric-loom`, as now.

## Design

### 1. Layout

```
common/       vanilla-only code, mixins, payloads, datagen providers, assets, data, JUnit tests
fabric/       Fabric entrypoints, Fabric API calls, fabric.mod.json, the datagen runner
neoforge/     NeoForge entrypoints, NeoForge event calls, neoforge.mods.toml
```

- `common` compiles with ModDevGradle in vanilla mode (`neoFormVersion`), as the template does. Loom is not needed
  there.
- Each loader module adds the `common` sources and resources to its own source set. Mixins stay inside the jar of the
  loader.
- Package names stay `dev.satyrn.wolfarmor`. The loader packages are `dev.satyrn.wolfarmor.fabric` and
  `dev.satyrn.wolfarmor.neoforge`.
- `gradle.properties` holds both loader versions. The mod version comes from the release tag (see the actions spec).

### 2. The platform layer

`common` defines the interface `Platform` and loads the implementation with `ServiceLoader`. Each loader module
provides one implementation. The interface has only what the code needs.

| Method                                            | Fabric                                  | NeoForge                                        |
|---------------------------------------------------|-----------------------------------------|-------------------------------------------------|
| `configDir()`                                     | `FabricLoader.getConfigDir`             | `FMLPaths.CONFIGDIR`                            |
| `isClient()`                                      | `FabricLoader.getEnvironmentType`       | `FMLEnvironment.dist`                           |
| `send(player, payload)`                           | `ServerPlayNetworking.send`             | `PacketDistributor.sendToPlayer`                |
| `sendToTracking(entity, payload)`                 | `PlayerLookup.tracking` and `send`      | `PacketDistributor.sendToPlayersTrackingEntity` |
| `sendToServer(payload)`                           | `ClientPlayNetworking.send`             | `PacketDistributor.sendToServer`                |

The events are not methods of `Platform`. Each loader calls the common handlers from its own event.

- `WolfEvents.onStartTracking(player, entity)`, `onStopTracking(player, entity)`, `onUseEntity(player, hand, entity)`.
- `DungeonLoot.modify(tableId, builder)` for the loot table change.
- `WolfCreativeTabs.fill(output)` for the creative tab.
- `WolfClientEvents.onJoin`, `onEntityLoad`, `onEntityUnload` for the client.

The loader modules only connect each event to its handler. A handler never imports a loader class.

### 3. Network compatibility

All payload ids and codecs live in `common`. They are the same bytes on both loaders. This gives wire compatibility, if
the 2 loaders carry a custom payload in the same way.

The mod must not use `ServerPlayNetworking.canSend` or an equivalent. These calls read the channel list of the loader,
and the 2 loaders keep that list in different ways.

- A new serverbound payload `HelloPayload` (`wolfarmor:hello`) carries the protocol number. The client sends it once
  after it joins, if it has the mod.
- The server keeps a set of players that sent it. `ClientSupport.hasMod(player)` reads that set. The set is cleared on
  disconnect.
- The 7 clientbound payloads are sent only to players in the set. A vanilla client gets none, as now.
- Both loaders register all 8 payloads as optional. A server that has the mod accepts a client that has not.
- The protocol number lets a later version refuse an old client. The first version accepts only number 1.

A table of the 6 combinations decides the test (see the tests): server Fabric or NeoForge, client Fabric, NeoForge or
vanilla.

### 4. Client render state

`FabricRenderState` and `RenderStateDataKey` are Fabric API. NeoForge has no equal API in this form.

- Replace them with a mixin in `common` that adds a field to `LivingEntityRenderState` through a duck interface
  `WolfRenderData`. The 9 uses change to `state.wolfarmor$data()`.
- The mixin is client only and is the same on both loaders.

### 5. Layers and rendering

- Fabric: `LivingEntityRenderLayerRegistrationCallback`.
- NeoForge: `EntityRenderersEvent.AddLayers`.
- Each loader calls `WolfClientLayers.add(wolfRenderer, context)` in `common`. The layer classes stay in `common`.

### 6. Config

`WolfConfig` reads `Platform.configDir()` in place of `FabricLoader`. The files and the YAML
format (`2026-12-04-yaml-config.md`) stay. A config from a Fabric install works on NeoForge without change.

### 7. Datagen

- The providers move to `common`. They extend vanilla `DataProvider`, not the Fabric API classes, where this is
  possible.
- The Fabric module runs datagen (`runDatagen`) and writes the output to `common/src/generated/resources`.
  NeoForge does not run datagen. It reads the same files.
- Where a provider needs a Fabric API class, a thin Fabric subclass stays in the `fabric` module.
- The check of the actions spec fails the build if a datagen run changes the committed output.

### 8. Metadata

- `fabric/src/main/resources/fabric.mod.json`: as now, with the entrypoints of the Fabric module.
- `neoforge/src/main/resources/META-INF/neoforge.mods.toml`: mod id, version, `side = "BOTH"` for the mod dependency
  on Minecraft and NeoForge, and no required client side.
- Both files get the version by `processResources` expansion.
- The mixin config files stay in `common`. Each loader metadata file lists them.
- The jar names are `wolfarmor-fabric-<version>.jar` and `wolfarmor-neoforge-<version>.jar`. The standalone resource
  pack `wolfarmor-resourcepack-<version>.zip` stays as it is and is built once from `common`.

### 9. Launch tasks

Each loader module has its own launch tasks for a development client and a development server.

| Task                       | Starts                                              | Run folder            |
|----------------------------|-----------------------------------------------------|-----------------------|
| `:fabric:runClient`        | Fabric development client                           | `run/fabric/client`   |
| `:fabric:runServer`        | Fabric dedicated server                             | `run/fabric/server`   |
| `:neoforge:runClient`      | NeoForge development client                         | `run/neoforge/client` |
| `:neoforge:runServer`      | NeoForge dedicated server                           | `run/neoforge/server` |
| `:fabric:runDatagen`       | Datagen, output to `common/src/generated/resources` | `run/fabric/datagen`  |

- Fabric: Loom creates `runClient` and `runServer`. The `loom { runs { ... } }` block sets the run folder, the
  program arguments and the `eula` file.
- NeoForge: ModDevGradle creates the tasks from `neoForge { runs { client { client() } server { server() } } }`. The
  block sets `gameDirectory` and `programArguments`. The builder must check the exact DSL for the ModDevGradle version
  of the template.
- The 2 loaders must not share a run folder. A world, a config file or a `mods` folder of one loader must not load in
  the other.
- The client tasks keep the dev account argument that the build has now (`--username`). A property `dev_username` in
  `gradle.properties` holds the name, so each loader reads 1 value.
- The server tasks write `eula=true` in their run folder, with the same comment as the build has now. They set
  `online-mode=false` in `server.properties` if the file does not exist, so a development client of any account can
  join.
- A server task does not end by itself. A developer stops it with `stop` in the console or with Ctrl+C. A script or a
  test must not call it. The server checks of the actions spec use the built jar instead.
- A client and a server of different loaders run together for the 6 combinations. The default ports do not conflict,
  because only 1 server runs at a time. A property `-Pdev_server_port` changes the port of the server.
- The root project has no `runClient` or `runServer` task. The call must name the loader. This prevents a start of the
  wrong loader.
- The same run configurations appear in the IDE import. The `.vscode` and the Eclipse files in the repository are not
  generated by this spec.
- `CLAUDE.md` lists `./gradlew runServer` and `./gradlew runClient`. These lines change to the 4 names above, and to
  `:fabric:runDatagen`.

### 10. Order of work

1. Create `common`. Move the vanilla-only code, the payloads, the data and the 9 tests. Fabric still builds, and
   `:fabric:runClient` and `:fabric:runServer` work with the new run folders.
2. Add `Platform` and the common handlers. Move each Fabric call behind it. Fabric builds and runs as before.
3. Replace `FabricRenderState`, and add the hello handshake. Check on Fabric.
4. Add the `neoforge` module with its 2 launch tasks. Connect the events. Check on NeoForge.
5. Run the 6 combinations.

## Approaches

| Approach   | Description                                                                                              | Trade-off                                                                                                                      |
|------------|----------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------|
| A (picked) | `common`, `fabric` and `neoforge` modules. Source inclusion. A `Platform` interface and `ServiceLoader`. | The layout of the public templates. The most code stays in `common`. Mixin targets must be vanilla classes.                    |
| B          | Architectury API and its Loom.                                                                           | Event and network wrappers exist. It adds a runtime dependency, and 26.x support is not confirmed. Refused.                    |
| C          | Stonecutter with one source tree.                                                                        | It also handles many versions. This spec needs only 1 version. The preprocessor markers make the code harder to read. Refused. |
| D          | Keep the Fabric module and copy the code into a second NeoForge project.                                 | Fast to start. Every change needs 2 edits. Refused.                                                                            |

## Risks

- The wire compatibility between the 2 loaders is not proved. Each loader may add its own framing or a channel check
  that blocks the other loader. The hello handshake lowers the risk. The builder must run all 6 combinations first,
  before the rest of the work.
- The vanilla client path needs the NeoForge server to accept a client that has no mod. The `optional` setting of the
  payloads must do this. The builder must check.
- `common` compiles against vanilla. A class that uses a Fabric-only mixin extra fails there. Mixin extras are not
  used now.
- Access to vanilla internals that NeoForge changes with its own patches. The builder must test the `Wolf` and the
  `LivingEntity` mixins on NeoForge, because NeoForge patches those classes.
- `ServiceLoader` on NeoForge needs the service file in the right module layer. The builder must check, or use a static
  `Platform.INSTANCE` that each loader sets at start.
- NeoForge and the loot table change. The Fabric event changes a table in place. NeoForge uses a global loot modifier or
  an event. The builder must keep the same drop odds. The spec of the dungeon loot has the numbers.

## Interactions

- All specs after this one write code in `common`. A call to a loader API needs a new `Platform` method or an event
  handler.
- The display rig, the Mangudai sync and the status sync use `PlayerLookup` and `EntityTrackingEvents` now. They use
  `Platform` and the handlers after the move.
- The enchantment spec uses a Fabric event (`TAGS_LOADED`) to rebuild a set. NeoForge has `TagsUpdatedEvent`. Add it to
  the handler list when that spec is built.

## Tests

- The 9 JUnit tests run in `common` and need no loader.
- A JUnit test that `Platform` has an implementation on each loader classpath, and that `common` has no import of
  `net.fabricmc` or `net.neoforged` (a text scan of the sources).
- JUnit: the `HelloPayload` codec round trip. The `hasMod` set adds on hello and clears on disconnect.
- The gametest spec holds the game tests for each loader.
- Manual or CI, 6 combinations: server Fabric and NeoForge against client Fabric, NeoForge and vanilla. Each client
  joins, opens the wolf screen and sees the layers (mod clients) or the plain menu (vanilla).
- Both jars start a dedicated server with no error in the log.
- The 4 launch tasks exist (`./gradlew :fabric:tasks --all` and `:neoforge:tasks --all` list them). A developer client
  starts from each client task and reaches the title screen. A developer server starts from each server task and prints
  the `Done` line.

## Open questions

- Is the Fabric Loom plugin able to build the `fabric` module with a `common` module that uses ModDevGradle? The
  template of the same layout says yes. The builder must confirm with Loom `1.19`.
- Does NeoForge for 26.3 exist as a stable build? The builder must pick the newest build for 26.3 and write it in
  `gradle.properties`.
- Should the NeoForge jar carry a Fabric-independent config screen? Not now. The config is a YAML file with comments.
  The screen class stays in `common`.
- Should the protocol number be a payload field or part of the mod version? Proposal: payload field.
