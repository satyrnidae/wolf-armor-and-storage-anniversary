# Wolf Mending: experience orbs repair wolf gear

Status: draft. Scope: server code (1 mixin, 1 plain class), tests. No datagen change, no client code.
Base spec: `2026-12-03-wolf-armor-enchantments.md`. That spec leaves Mending through orbs as an open question. This
spec answers it.

## Goal

A tame wolf that wears or holds a damaged item with Mending collects nearby experience orbs.

- The orb flies to the wolf, as it flies to a player.
- The wolf touches the orb and uses the experience to repair its items.
- If the items need less experience than the orb holds, the wolf passes the rest to its owner.

## Rules

- The mod registers nothing in a game registry. A vanilla client must join.
- The mixin stays thin. The decisions live in a plain class `WolfXp` that JUnit can test.
- The repair uses the vanilla Mending effect (`REPAIR_WITH_XP`), so modded enchantments with that effect also work.
- A wolf ignores orbs when it has no damaged item with Mending. Orbs then go to players as in vanilla.

## Legacy behavior

Source: `D:\satyrnidae\minecraft\mods\wolf-armor-and-storage-1.12.2`. The wolf repaired its armor from the orbs that
touched it. The legacy mod did not pull the orbs and did not pass the rest to the owner. The 1.19.2 and Fabric 4.x ports
have no such code.

## Facts of Minecraft 26.3

Checked with the decompiled `ExperienceOrb` and `EnchantmentHelper`.

- `ExperienceOrb.followNearbyPlayer` finds the nearest player within 8 blocks. It adds a velocity of
  `(1 - distance / 8)^2 * 0.1` toward the point at half eye height of that player. The field `followingPlayer` holds
  the target. The method is private.
- `ExperienceOrb.playerTouch(Player)` runs the pickup. It requires `takeXpDelay == 0`, sets it to 2, calls
  `player.take(orb, 1)`, repairs items, gives the rest with `giveExperiencePoints`, then lowers `count`. At 0 the orb
  is discarded. An orb with `count` above 1 is a merged stack of orbs with the same value.
- Only a `ServerPlayer` collects an orb. A wolf has no pickup path.
- `repairPlayerItems` is private. It calls
  `EnchantmentHelper.getRandomItemWith(REPAIR_WITH_XP, entity, ItemStack::isDamaged)` and
  `EnchantmentHelper.modifyDurabilityToRepairFromXp`. It repairs 2 durability for each experience point by default. It
  recurses with the remainder.
- Mending uses the slot group `any`. `getRandomItemWith` already includes the `BODY`, `MAINHAND` and `OFFHAND` slots of
  a wolf. The builder must confirm this on the third part of `EnchantmentHelper` that this check did not read.
- The orb ticks on the client too (`MoveSimulationType.SERVER_AND_CLIENT`). The client orb follows only the local
  player. The server sets `needsSync` for an orb that it moves by its own rules.
- `ServerPlayer.giveExperiencePoints(int)` adds points and does not repair items. The pickup code repairs first.

## Design

### 1. `WolfXp`

A new plain class `world.entity.animal.wolf.WolfXp` has these methods.

- `wants(wolf)`: true if the wolf is tame, alive and not sleeping, and `needsXp(wolf)` is true.
- `needsXp(wolf)`: true if any stack in the equipment slots of the wolf is damaged and has an enchantment with
  `REPAIR_WITH_XP`. The gear in `WolfStorage` that is not in a slot does not count.
- `absorb(wolf, amount)`: repairs the items of the wolf with the vanilla algorithm and returns the remainder.
  The code copies `repairPlayerItems` and takes any `LivingEntity`. A shared copy also serves the owner (see below).
- `ownerOnline(wolf)`: the `ServerPlayer` of the owner, or null. The lookup is
  `server.getPlayerList().getPlayer(ownerUuid)`. An owner in another dimension counts as online.
  `Wolf.getOwner()` does not work here, because it returns null if the owner is not in the same level.
- `collect(wolf, orb)`: runs the pickup (see the mixin).

### 2. Mixin `ExperienceOrbMixin`

Target: `ExperienceOrb`. A new field `wolfarmor$wolf` (weak reference to the target wolf) and a shadow of `count`.

- `followNearbyPlayer` at `TAIL`, server side only.
  - Every 10 ticks, or if the target is invalid, search for a wolf. The search is
    `level.getEntitiesOfClass(Wolf.class, box.inflate(8), WolfXp::wants)`. Take the nearest.
  - If a player is the target and the player is nearer than the wolf, keep the player. Else set `followingPlayer` to
    null and pull the orb toward the wolf with the vanilla formula. The point is the middle of the wolf box.
  - Set `needsSync` each tick of a pull, so a client that has the mod and a client that has not see the same motion.
- `tick` at `TAIL`, server side only. If the orb has a wolf target and its box intersects the wolf box, call
  `WolfXp.collect(wolf, this)`.
- `collect` does these steps, once for each call:
  1. `wolf.take(orb, 1)` sends the take animation.
  2. `remainder = absorb(wolf, orb.getValue())`.
  3. If `remainder > 0` and the owner is online, repair the owner items with the same algorithm, as vanilla does,
     then call `owner.giveExperiencePoints(rest)`.
  4. Lower `count`. At 0, discard the orb.
- The pickup delay of vanilla (`takeXpDelay`) does not apply. A wolf takes at most 1 orb of a stack each tick, by the
  same limit: the call runs once for each orb tick.

The mixin has no other logic.

### 3. The remainder with no online owner

If the owner is offline, the wolf cannot pass the rest on. Proposal: the wolf keeps nothing. The rest becomes new orbs
at the wolf position with `ExperienceOrb.award(level, pos, remainder)`. The wolf has no damaged item then, so `wants` is
false and no loop starts. A player may collect these orbs later. The experience is never lost.

## Approaches

| Approach   | Description                                                                 | Trade-off                                                                                  |
|------------|-----------------------------------------------------------------------------|--------------------------------------------------------------------------------------------|
| A (picked) | Mixin on `ExperienceOrb`. The orb finds the wolf and calls the plain class. | 1 thin mixin. Orbs fly to the wolf. Needs a check of the client motion.                    |
| B          | Mixin on `Wolf`. The wolf scans for orbs each tick and takes them.          | No orb mixin. Orbs do not fly to the wolf, and a scan runs for each wolf. Refused.         |
| C          | Event hook on orb spawn that gives the experience to the wolf at once.      | No motion and no touch. It breaks the rule that an orb goes to the nearest taker. Refused. |

The user asked for travel to the wolf. Approach A is the only one that does this.

## Interactions

- Mending on the wolf armor needs the enchantments spec. Without it the armor has no Mending, but a weapon in the main
  hand may still have it.
- Curse of Vanishing and other enchantments do not change this.
- A wolf in a Mangudai state keeps collecting orbs. The wolf stays in its goals.
- A sitting wolf collects orbs. The wolf does not need to move.
- Orbs from a player kill: the player stands near the wolf and the orb goes to the nearer taker. A wolf at the side of
  its owner takes about half of the orbs while it has damaged gear.
- Several wolves with damaged gear: the nearest wolf takes the orb. A merged stack goes 1 orb at a time, so the stack
  spreads across the wolves that stay in range.
- Experience bar of the owner: the owner gets the rest only. The owner may still lose orbs to the wolf. This is the
  intended trade.
- A client without the mod sees the take animation and the flying orb. It needs no resource.

## Risks

- The client orb moves by its own rules and does not know the wolf. The server must send position changes. The builder
  must check that no visible jitter occurs, in a client with and a client without the mod.
- `getEntitiesOfClass` for each orb every 10 ticks costs time at an XP farm with many orbs. The search runs only if
  at least 1 tame wolf is loaded in the level. A static count of loaded tame wolves with `needsXp` gives the gate.
  The builder must measure it with 500 orbs.
- A wolf that is far from its owner can drain orbs that the player earned. This follows from the rule that the nearest
  taker wins.

## Tests

- JUnit: `needsXp` for a wolf that has no gear, undamaged Mending gear, damaged gear without Mending, and damaged gear
  with Mending in `BODY`, `MAINHAND` and `OFFHAND`.
- JUnit: `absorb` repairs 2 durability for each point, repairs several stacks in turn, and returns the remainder. An
  orb of 10 on a stack with 4 damage returns 8.
- JUnit: `collect` with an owner online gives the remainder to the owner. With no owner online, it makes new orbs.
- JUnit: `wants` is false for an untamed, dead or sleeping wolf.
- Game test: an orb of 3 near a wolf with a damaged Mending stack flies to the wolf and repairs the stack. The orb is
  gone.
- Game test: the nearer of a player and a wolf takes the orb.
- Game test: a wolf with undamaged gear leaves the orb to the player.
- Game test: with 20 orbs and no player near, the wolf gear repairs fully, and the owner gets the remainder.
- In game, with a vanilla client: the orb flies in a smooth path, and the take animation shows.

## Open questions

- Nearer taker or player first? Proposal: the nearer taker, so an owner who stands at a farm still gets orbs.
- Should a wolf that sits next to a player skip orbs, so that players do not lose experience? Proposal: no.
- Offline owner: new orbs (proposal) or discard the rest?
- Owner in another dimension: pass the experience at once (proposal) or treat the owner as offline?
- Should an option in the config switch the feature off? Proposal: no. The rule "wolf has no damaged Mending gear"
  already makes the feature rare.
