# Game tests: server and client

Status: draft. Scope: test source sets, a test harness, the first test list, run tasks. Related specs:
`2026-12-04-multiloader.md` and `2026-12-04-github-actions.md`.

## Goal

The mod has automated tests that run in a real game.

- Server game tests check the wolf logic inside a running server level.
- Client game tests start a real client, join a world and check what the player sees.
- The tests run in the local build and in CI. They run on Fabric. The server tests also run on NeoForge.

## Rules

- A test must not need a human.
- A test body is in `common` where it can be. Only the loader registration is in the loader module.
- A test never writes to `run/`. Test worlds live in the build folder.
- JUnit tests stay for code that needs no game. A game test is for code that needs a level, an entity or a client.

## Now

9 JUnit tests exist. They cover pure code: JSON output, names, status values, placement matrices and menu layouts. No
test starts a game. The 26.x client jar harness (`tests/java` of the foxcraft repo) is for datapacks and is not used
here.

## Facts

The facts come from the Fabric documentation for 26.1.2 and the NeoForge documentation. They were not run in this
project.

Fabric:
- Loom configures the tests through `fabricApi.configureTests { ... }`. The options are `createSourceSet`, `modId`,
  `enableGameTests`, `enableClientGameTests` and `eula`.
- With `createSourceSet = true` the tests live in a source set `gametest`, under `src/gametest/java`. A second
  `fabric.mod.json` in `src/gametest/resources` lists the entrypoints.
- Server tests are the entrypoint `fabric-gametest`. A class has methods with `@GameTest` that take a `GameTestHelper`.
  The class may implement `CustomTestMethodInvoker`.
- Server game tests run with the `build` task.
- Client tests are the entrypoint `fabric-client-gametest`. A class implements `FabricClientGameTest` with
  `runTest(ClientGameTestContext)`. The context creates a singleplayer world with `context.worldBuilder().create()`,
  waits for chunks, runs commands, takes screenshots and clicks.
- `runClientGameTest` runs the client tests on a developer computer.
- For CI, Loom has a `ClientProductionRunTask` that runs the built jar in a production client, with a virtual display.
  `-Dfabric.client.gametest.disableNetworkSynchronizer=true` avoids a known failure on GitHub runners.

NeoForge:
- Server game tests register in `RegisterGameTestsEvent` or by the data-driven `TEST_INSTANCE` registry in the new
  versions. A test is a method with `@GameTest`, or a data file. The gametest run is `runGameTestServer`.
- A client test API from NeoForge is not confirmed for 26.x.

## Design

### 1. Source layout

```
common/src/gametest/java/dev/satyrn/wolfarmor/gametest/    test bodies, no loader import
fabric/src/gametest/java/.../FabricWolfGameTests            registers the bodies for Fabric
fabric/src/gametest/java/.../FabricWolfClientTests          client tests
neoforge/src/gametest/java/.../NeoWolfGameTests             registers the bodies for NeoForge
```

A body is a static method `void check(GameTestHelper helper)` in `common`. The loader class calls it. If the
registration needs an annotation on each method, the loader class has 1 thin method for each body that calls the body.
A text scan test makes sure that every body has a thin method on each loader.

### 2. Helpers

`WolfTestKit` in `common` gives short calls for the test bodies.

- `tamedWolf(helper, owner)`: spawns a tame wolf at a fixed place with a fake owner `ServerPlayer`.
- `giveArmor(wolf, tier)`, `giveChest(wolf)`, `giveWeapon(wolf, stack)`: write to the wolf gear as the mod does it.
- `interact(helper, player, wolf, stack)`: runs the use of an item on the wolf as a player.
- `connectionLog(player)`: a fake connection that records the packets that the server sends. It decodes the payloads
  of this mod.
- `hasMod(player, boolean)`: sets the hello state, so a test can act as a vanilla client.

### 3. Server game tests: the first list

| Test                          | Check                                                                                                                  |
|-------------------------------|------------------------------------------------------------------------------------------------------------------------|
| armor_equip                   | A player puts wolf armor on a wolf. The body slot holds it. The armor value of the wolf rises.                         |
| armor_not_horse               | Vanilla horse armor does not go on a wolf. Wolf armor does not go on a horse.                                          |
| chest_persist                 | A chest with items saves and loads with the wolf. A new wolf from the saved data has the items.                        |
| chest_drop                    | A dead wolf drops the chest items and the armor once.                                                                  |
| weapon_attack                 | A wolf with a sword deals the damage of the sword.                                                                     |
| shield_block                  | A wolf with a shield takes less damage from the front.                                                                 |
| sync_has_mod                  | A player with the mod gets the 4 sync payloads on start of tracking. A player without it gets none.                    |
| display_rig                   | A player without the mod gets the display entities of the rig. They are removed on stop of tracking.                   |
| plain_menu                    | A player without the mod opens the plain menu with the placeholder items. A player with the mod gets the open payload. |
| name_rewrite                  | The status name of a wolf shows for a vanilla player and not twice for a mod player.                                   |
| auto_eat                      | A hurt wolf with food in its gear eats and heals.                                                                      |
| mangudai_phase                | A wolf with a Mangudai rider moves through WAIT, DRAW and HOLD with the set timing.                                    |
| loot_dungeon                  | The loot table of a dungeon chest has the wolf armor entry.                                                            |

Specs that are not built yet add their tests when they are built: enchantments (Protection reduces damage, Curse of
Binding blocks removal, a book joins wolf armor and not horse armor) and Mending (an orb flies to the wolf and repairs
the stack, the excess goes to the owner).

Each test has a small structure. The structure is a platform of 5 by 5 blocks, empty. It is made in code with
`helper.setBlock`, so no structure NBT file needs to be saved.

### 4. Client game tests

Client tests run on Fabric only (see the open questions).

| Test              | Steps                                                                                                                                                        |
|-------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| join_and_layers   | Create a world. Spawn a tame wolf with iron armor and a chest through commands. Look at it. Take a screenshot. Check that the world has no error in the log. |
| wolf_screen       | Interact with the wolf. Wait for the screen. Check that the menu is the mod menu. Take a screenshot. Close it.                                               |
| no_mod_path       | Start with `-Dwolfarmor.test.noHello=true`. The client does not send the hello payload. Interact with the wolf. The menu is the plain menu.                  |
| status_nameplate  | A hurt wolf shows the status line. A screenshot is taken.                                                                                                    |
| config_reload     | Change the config file (YAML). The renderer reads the new value after a reload.                                                                              |

- The property `wolfarmor.test.noHello` is read only in the hello sender. It sits in the mod code, not in the test code.
  Its only effect is to skip the send. The name is documented in the code comment.
- The screenshots go to `build/run/clientGameTest/screenshots`. The CI uploads them. The tests do not compare pixels.
  A person looks at them. A pixel compare is for a later spec.
- A client test never depends on the time of day or on random values. It sets the game rules and the seed.

### 5. Build setup

- The `fabric` module applies `fabricApi.configureTests` with `createSourceSet = true`, `modId = "wolfarmor-test"`,
  `eula = true`. The `eula` line must have a comment that says that the project owner agrees to the Minecraft EULA.
- The `neoforge` module adds a `gametest` source set, a `gameTestServer` run and a `neoForge { unitTest { ... } }`
  block if the template needs it. The builder copies the NeoForge docs.
- Tasks: `./gradlew :fabric:build` runs the Fabric server tests. `./gradlew :neoforge:build` runs the NeoForge server
  tests. `./gradlew :fabric:runClientGameTest` runs the client tests.
- The root task `gameTest` depends on all 3 and has no output of its own.

## Approaches

| Approach   | Description                                                                                         | Trade-off                                                                                                                                       |
|------------|-----------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------|
| A (picked) | Test bodies in `common`. Thin loader classes. Server tests on both loaders. Client tests on Fabric. | Most code is shared. The client tests do not cover NeoForge.                                                                                    |
| B          | Write each test twice, once for each loader.                                                        | No shared helper. Twice the work and the 2 sets drift apart. Refused.                                                                           |
| C          | Use the vanilla test framework with data-driven `TEST_INSTANCE` files only.                         | No loader API. Hard to write the fake connection and the hello state in data. Refused for now.                                                  |
| D          | Test through a bot client that joins a real server.                                                 | It tests the real wire. It needs a bot library. It is a good tool for the 6 combinations of the multi-loader spec, but it is out of scope here. |

## Risks

- The client gametest API changes between releases. The builder must check the 26.3 version of `fabric-api` for
  the names.
- A test that uses a fake connection must not break the packet listener. The builder must decide whether to make a
  real `EmbeddedChannel` or a stub of `Connection`.
- Client tests are slow (a full client start, about 1 to 3 minutes) and may fail on a CI runner that has no GPU. The
  actions spec sets a separate job for them.
- NeoForge server tests may need a different structure source than Fabric. The structure by code avoids it.
- The fake owner player is a `ServerPlayer`. A test must not leave it in the level after the test.

## Tests of the tests

- Make a test fail on purpose in a draft branch (for example expect the wrong armor value). The run must fail. The CI
  job must show it in red.
- Each test body appears once on each loader that the spec names. A JUnit test scans the sources for this.

## Open questions

- Is there a client game test API for NeoForge in 26.x? If not, proposal: a smoke test that starts a NeoForge client
  with `runClient`, joins, and quits through an environment flag. This needs a small hook in the mod. Not now.
- Is a pixel compare worth it? Proposal: not now.
- Should the first client test also check the Fabric to NeoForge connection? Proposal: no. Build the 6 combination check
  as a separate bot-client job later (approach D).
