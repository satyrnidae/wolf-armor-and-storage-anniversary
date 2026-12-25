# Wolf stance: wolves sprint and sneak with their owner, and sprint to chase

Status: draft. Scope: server code (1 mixin, 1 plain class), 3 config options, 1 datagen tag entry, tests.
No client code and no new network payload.
Base specs: `2026-12-03-wolf-armor-enchantments.md` (issue 1, PR 8) and `2026-12-04-yaml-config.md`.
This spec adds Swift Sneak to the enchantments of that base spec.

## Goal

A tame wolf copies the movement stance of its owner.

- If the owner sprints, the wolves of the owner sprint.
- If the owner sneaks, the wolves of the owner sneak.
- If a wolf chases an enemy, the wolf sprints until it reaches the enemy.
- A wolf in a sneak stance moves at the sneak speed. Swift Sneak on the wolf armor raises that speed.

## Rules

- The mod registers nothing in a game registry. A vanilla client must join.
- The mixin stays thin. The decisions live in a plain class `WolfStance` that JUnit can test.
- The feature uses the vanilla flags `setShiftKeyDown` and `setSprinting`. A vanilla client then sees the same state.
- Datagen writes the enchantment tag. Do not edit `src/generated/resources`.

## Non-goals

- A new wolf model pose or animation for sneak and sprint. See the open questions.
- Stance copy for wolves of other players, wild wolves and other tameable animals.
- A chase sprint for wild wolves. See the open questions.
- A command for a wolf to sneak or sprint on its own.
- The edge guard of a sneaking player. A sneaking wolf may still fall off an edge.

## Anti-goals

- A wolf that keeps a stance after its owner stops. The stance must end within 1 tick of the owner.
- A wolf that sprints while it stands still, sits, or stands next to its target.
- A sneaking wolf that ignores an enemy because the owner sneaks. The chase overrides the owner stance.
- A speed bonus that makes a sprinting wolf unable to stay near its owner. Wolves already outrun players.

## Facts of Minecraft 26.3

Checked with the decompiled `Entity`, `LivingEntity`, `LocalPlayer`, `Attributes` and `Enchantments`.

- `Entity.setShiftKeyDown` sets shared flag 1. `Entity.setSprinting` sets shared flag 3. Both flags sync to every
  client in the entity data. A wolf does not set them by itself.
- `LivingEntity.setSprinting` also adds the transient modifier `SPEED_MODIFIER_SPRINTING` to `movement_speed`.
  The call removes it again with `false`. So a sprinting wolf runs faster with no extra code.
- `setShiftKeyDown` changes no speed for a mob. The sneak slowdown of a player is client code. `LocalPlayer.modifyInput`
  scales the input by the attribute `sneaking_speed`.
- `Attributes.SNEAKING_SPEED` has the default 0.3, the range 0 to 1, and is syncable. Only `Player.createAttributes`
  adds it. A wolf has no `sneaking_speed`.
- Swift Sneak is an attribute effect on `sneaking_speed`. It uses the slot group `legs`. The base spec maps the wolf
  body slot to the armor slot groups, so the slot group of Swift Sneak already matches.
- `Entity.isDiscrete`, `isSteppingCarefully` and `isSuppressingBounce` return `isShiftKeyDown`. The renderer shortens
  the name tag range for a discrete entity. The wolf status spec already lowers its name tag for a sneaking wolf.
- The builder must check these 2 facts.
  - Step game events. A sneaking entity should not send step vibrations. Then a sneaking wolf does not wake a sculk
    sensor or a Warden.
  - The vanilla wolf renderer ignores the sneak flag. The wolf then looks the same while it sneaks.

## Design

### 1. `WolfStance`

A new plain class `world.entity.animal.wolf.WolfStance`.

- `chases(wolf)`: true if all of these hold.
  - `sprintWhenChasing` is on in the config.
  - The wolf is tame, alive, not sitting and not a passenger.
  - The wolf has a living attack target.
  - The wolf is farther than `chaseMinDistance` (2 blocks) from the target, so the wolf stops sprinting when it bites.
  - The wolf is not in water and `isMoving` is true.
- `follows(wolf, owner)`: true if all of these hold.
  - `matchOwnerStance` is on in the config.
  - The wolf is tame, alive and not sitting.
  - The wolf is not a passenger and has no attack target.
  - The owner is a player in the same level, within `stanceRadius` blocks of the wolf, and is not a spectator.
- `stanceOf(wolf)`: returns `SNEAK`, `SPRINT` or `NONE`. The first matching rule wins.
  1. `SPRINT` if `chases`. The owner does not need to be near.
  2. `NONE` if the wolf has an attack target and does not chase. A wolf in a fight has no owner stance.
  3. `SNEAK` if `follows` and the owner has `isShiftKeyDown`.
  4. `SPRINT` if `follows`, the owner has `isSprinting`, the owner is not in water, and the wolf moves.
  5. Otherwise `NONE`.
- `isMoving(wolf)`: true if the navigation of the wolf is active or the horizontal speed is above 0.01 blocks per tick.
- `sneakSpeed(wolf)`: the factor for the sneak speed. Base 0.3 plus the sum of the `sneaking_speed` modifiers of the
  worn enchantments. The result is clamped to 0 through 1. See the approaches for the source of the modifiers.
- `apply(wolf, stance)`: sets both flags, then adds or removes the sneak modifier.
  - The sneak modifier is transient. Its id is `wolfarmor:stance_sneak`.
  - Its operation is `ADD_MULTIPLIED_TOTAL`. Its amount is `sneakSpeed - 1`.
  - `apply` makes no call if the flags and the modifier already match. This keeps the entity data free of writes.

The owner lookup uses `TamableAnimal.getOwner`. `follows` is false for a wolf whose owner is in another level. This is
correct, because the owner stance only matters near the owner. The chase sprint does not need the owner.

### 2. Mixin on `Wolf`

Target: `Wolf`. Inject at `TAIL` of `customServerAiStep`, server side only.

- Every tick, compute `stanceOf(this)` and call `apply`. `stanceOf` looks up the owner itself.
- The mixin has no other logic.

A tick of delay after the owner changes stance is accepted. The anti-goal of 1 tick allows it.

### 3. Config

Three options in `WolfConfig`, as fields with Javadoc, as the YAML config spec requires.

| Option             | Type    | Default | Meaning                                                    |
|--------------------|---------|---------|------------------------------------------------------------|
| `matchOwnerStance` | boolean | true    | Wolves sprint and sneak with their owner.                  |
| `stanceRadius`     | int     | 24      | Maximum distance in blocks between the wolf and the owner. |
| `sprintWhenChasing`| boolean | true    | Tame wolves sprint while they chase an enemy.              |

### 4. Datagen

Add `minecraft:swift_sneak` to the tag `wolfarmor:wolf_armor` in `WolfJsonProvider`. No other datagen change.
The lang file needs no change. The enchantment name is vanilla.

## Approaches

### Stance source

| Approach     | Description                                                                        | Trade-off                                                            |
|--------------|------------------------------------------------------------------------------------|----------------------------------------------------------------------|
| A (proposed) | Poll the owner each tick in a mixin on `Wolf` and set the flags.                   | 1 thin mixin. 1 tick of delay. Cost is 1 owner lookup for each wolf. |
| B            | Event hook on the owner flag change that updates the wolves of the owner.          | No poll. The flag has no event, and wolves that load later miss it.  |
| C            | Add a goal that copies the stance.                                                 | Goals can be pre-empted. A stance is state, not a behavior.          |

Approach A is the only one with no missed state. The cost is small, because `follows` fails early for a wild wolf.

### Sneak speed and Swift Sneak

| Approach     | Description                                                                                                       | Trade-off                                                                                      |
|--------------|-------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------|
| A            | Add `sneaking_speed` to the wolf attributes with a mixin on `Wolf.createAttributes`. Read the real value.         | Modded and vanilla enchantments work. A vanilla client logs a warning for each attribute sync. |
| B (proposed) | Keep the wolf attributes. `sneakSpeed` sums the `sneaking_speed` modifiers of the worn enchantments by itself.    | No attribute change and no client warning. The sum runs in Java and needs a cache.             |
| C            | Read only the level of Swift Sneak and compute `0.3 + 0.15 * level`.                                              | Simple. Modded effects on `sneaking_speed` do not work.                                        |

Approach B keeps the rule that a vanilla client must join without noise. The builder must find the vanilla call that
visits the attribute effects of a stack. The call `EnchantmentHelper.forEachModifier` is the first candidate. The result
changes only when the equipment changes, so the class caches it and clears the cache on an equipment change.

## Interactions

- Swift Sneak needs the base spec. Without it, the armor cannot hold Swift Sneak and the sneak speed stays 0.3.
- Sprint and speed enchantments. Soul Speed and Depth Strider change `movement_speed` and the water movement. They stack
  with the sprint modifier by the vanilla attribute rules.
- Wolf status name tag. The name tag lowers for a sneaking wolf. This now happens with a sneaking owner too.
- Mangudai. A wolf in a Mangudai spear charge has an attack target. The chase rule makes it sprint, which adds the
  vanilla sprint speed to the charge. The builder must check that the charge distance and timing still work.
- Sprint speed and bites. The sprint bonus ends when the wolf is within `chaseMinDistance`. The bite range is unchanged.
- Knockback. Vanilla adds extra knockback for a sprinting attacker in `Player.attack` only. A wolf attack has no such
  rule, so a sprinting wolf deals no extra knockback. The builder must confirm this.
- Target switch. When the wolf loses its target, the next tick clears the sprint flag.
- Owner sneak and combat. A sneaking owner and a chasing wolf give `SPRINT`. When the fight ends the wolf returns to
  `SNEAK` with the owner.
- A sitting wolf ignores the owner stance. A wolf that stops sitting picks up the stance on the next tick.
- Teleport. A wolf that teleports to the owner keeps the stance, because the next tick recomputes it.
- Leashed wolf. The wolf follows the stance. The leash does not change this.
- Chunk unload and reload. The flags are entity data and save to disk. The next tick resets them, so a stale flag lives
  for at most 1 tick.
- Wolf death and owner death. A dead wolf stops ticking. An owner who dies leaves `follows` false, because the owner is
  not alive. The wolf then resets.
- Server restart with a sneaking wolf. The saved flag clears on the first tick.
- Breeding, taming and the wolf `Brain`. None reads the 2 flags.

## Risks

- The step vibration check may show that a sneaking wolf still sends vibrations. The feature then has no stealth effect.
  It stays as a visual and speed feature. The spec records the result.
- The sneak slowdown may make a wolf lag behind a walking owner. Wolves teleport to the owner past the follow distance,
  so the lag has a bound. The builder must check this with a sneaking owner and a path of 30 blocks.
- The sprint flag on a wolf may change the animal sound or the particles. The builder must check a sprinting wolf for
  extra particles.
- Enchantment sync. A client without the mod does not need the sneak modifier, because it is server side.

## Tests

- JUnit: `stanceOf` for each row of a table of states. The states are tame, wild, sitting, passenger, with target, owner
  far, owner sneaking, owner sprinting, owner in water, wolf still, wolf moving.
- JUnit: sneak wins when the owner sneaks and sprints.
- JUnit: `chases` for a target at 10 blocks, a target at 1 block, a dead target, no target, a wild wolf, a sitting wolf,
  and `sprintWhenChasing` off.
- JUnit: a chasing wolf gives `SPRINT` when the owner sneaks, and when the owner is far or absent.
- JUnit: a wolf with a target at 1 block gives `NONE`, not the owner stance.
- Game test: a wolf runs at a zombie 10 blocks away, sets the sprint flag, and clears it within 1 tick of the bite
  range.
- Game test: a wolf that loses its target clears the sprint flag within 1 tick.
- JUnit: `sneakSpeed` for no armor, Swift Sneak 1, 2 and 3, and a value above 1 that clamps.
- JUnit: `apply` is idempotent and makes no write when the state already matches.
- Game test: a wolf follows a sprinting owner, sets the sprint flag, and runs faster than a wolf of a walking owner.
- Game test: a wolf follows a sneaking owner, sets the sneak flag, and moves slower than a wolf of a walking owner.
- Game test: both flags clear within 1 tick after the owner stops.
- Game test: a wolf with Swift Sneak 3 leggings moves faster in a sneak stance than a wolf without them.
- Game test: with `matchOwnerStance` off, a wolf never sets the flags.
- Game test: a sitting wolf and a wolf with an attack target never set the flags.
- In game, with a vanilla client: the wolf joins, shows no warning in the log, and shows the name tag lowered.
- In game: a sneaking wolf next to a sculk sensor. Record whether the sensor reacts.

## Open questions

- Chase sprint for wild wolves and for hostile wolves. Proposal: tame wolves only. A sprinting wild wolf is a danger
  change that the request did not ask for.
- Chase while the owner sneaks. Proposal: the chase wins (see anti-goals).
- Chase minimum distance. Proposal: 2 blocks.
- Radius. Proposal: 24 blocks, a little above the follow distance of a wolf. A smaller value lets a distant wolf keep
  its own pace.
- Sprint while the wolf stands still. Proposal: clear the flag, as this spec does. A wolf that sprints in place looks
  wrong.
- A visual sneak or sprint pose for the wolf model on a client with the mod. Proposal: a later spec. The first version
  uses the vanilla flags only.
- Swift Sneak table row. Proposal: change the row of the base spec to "yes". The builder edits that spec with this one.
- Wolves with a rider display. The display riding spec may attach a display entity. Proposal: the stance of the wolf
  does not change the display, because a display entity has no stance.
