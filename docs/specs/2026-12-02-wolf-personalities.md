# Wolf personalities

Status: implemented for the server (issue 3). The player sets it with `/wolfarmor personality <value>`. The option
`personalities` in `config/wolfarmor.json` turns it off. The stats panel, the screen button and the name display are
not done. The reason `OWNER_HURT` of the target section is not used. `OWNER_HURT_BY` is owner protection, and `COMMAND`
is the owner attack. The filter infers the reason, so no vanilla goal changes. Timid and cautious wolves never target a
skeleton, so the code does not remove the vanilla skeleton goal.

## Goal

A tamed wolf has a personality. The personality changes when the wolf fights, flees or protects its owner. There are
5 personalities: timid, cautious, normal, gallant and aggressive.

## Rules

- The mod registers nothing in a game registry. A client without the mod must join.
- The personality is part of `WolfData`. It is saved with the wolf. The default is normal.
- A wild wolf and a pup behave as in vanilla. The personality applies to an adult tamed wolf.
- No wolf ever attacks a Creeper, for any personality, by any trigger, and by command.
- Vanilla has `Wolf.wantsToAttack(target, owner)`. It refuses a Creeper, a Ghast, an armor stand, a wolf of the same
  owner, a tamed horse or pet, and a player that the owner cannot harm. Only `OwnerHurtByTargetGoal` and
  `OwnerHurtTargetGoal` call it. `HurtByTargetGoal` and the scan goals do not, so a Creeper can still become a target
  by them. This spec closes that gap: the Creeper check applies to every way a wolf gets a target.
- The new goals must call `wantsToAttack` and the Creeper check before they set a target.

## Personalities

The words "hostile" and "passive" use the vanilla mob category: a hostile mob is a `Monster`, or a mob that is
angry at the owner or at the wolf. A passive mob is any other mob that is not a player.

| Personality | Starts a fight | Attacks on command                | Protects the owner | Reaches                     |
|-------------|----------------|-----------------------------------|--------------------|-----------------------------|
| timid       | never          | passive mobs only                 | no, flees          | none                        |
| cautious    | never          | passive mobs only                 | yes, if attacked   | the attacker                |
| normal      | as vanilla     | as vanilla                        | as vanilla         | as vanilla                  |
| gallant     | on hostiles    | as vanilla                        | yes                | 16 blocks                   |
| aggressive  | on hostiles    | as vanilla                        | yes                | 16 blocks                   |

### Timid

- It avoids fights. It runs away from every hostile mob within 8 blocks, unless the wolf has no other option.
- It has no other option when it is cornered, when it cannot find a path away, or when it is leashed or sitting.
  A cornered wolf fights back as a normal wolf does.
- It does not protect the owner. It does not retaliate when it is hurt, unless it has no other option.
- It does not chase skeletons. It drops the vanilla skeleton goal, as the cautious wolf does.
- A command to attack a passive mob works. A command to attack a hostile mob does not work.
- The flight uses an avoid goal with the safe ground check of `WolfSpearGoal` (no drops).

### Cautious

- It never starts a fight. It does not pick a target by itself, with 2 exceptions below.
- It does not attack on command, except a passive mob.
- It protects the owner. If a mob attacks the owner, or hurts the owner, the wolf attacks that mob.
- It fights back when a mob hurts it.
- It does not chase skeletons. Vanilla wolves target any skeleton on sight (`NearestAttackableTargetGoal` for
  `AbstractSkeleton`, so also strays, bogged and wither skeletons). A cautious wolf drops this goal. Skeletons keep
  their distance and shoot, so a chase leads the wolf away from the owner.

### Normal

The vanilla behavior. The mod changes nothing.

### Gallant

- It attacks any hostile mob that targets the owner, or targets an ally of the owner, within about 16 blocks.
- An ally is another tamed wolf of the same owner, or a player that the owner can harm no more than the owner (use
  the team and the trust rules of vanilla, see the design). Decide the exact definition in the design.
- It protects the owner first. If 2 hostile mobs are candidates, it prefers the one that targets the owner over the
  one that targets the wolf itself. A mob that targets an ally comes after both.
- It does not start a fight with a hostile mob that targets nobody.
- It does not target a tiny slime (size 1), because it cannot do damage. This holds even if the tiny slime targets
  the owner. A magma cube of size 1 can do damage, so the rule does not apply to it.
- Other rules are as vanilla.

### Aggressive

- It attacks any hostile mob within about 16 blocks, also a mob that does not target the owner or an ally. This is the
  difference from gallant, which attacks only a hostile mob that targets the owner or an ally.
- It protects itself first. If 2 hostile mobs are candidates, it prefers the one that targets the wolf itself over the
  one that targets the owner. A hostile mob that targets nobody comes after both.
- It attacks a tiny slime too. This is the difference from gallant.
- It does not start a fight with a zombified piglin that is not angry. A zombified piglin is neutral, so the scan
  skips it until it is angry (`NeutralMob.isAngry`). This holds for the scan only (reason `PROXIMITY`). A zombified
  piglin that hurts the wolf, or that the owner commands the wolf to attack, is a valid target as in vanilla.
- It keeps the rules of the owner command, as vanilla.
- It does not attack a mob that a player has made peaceful, and it does not attack a passive mob by itself.

## Target selection

The wolf has target goals in `targetSelector`. The personality changes which goals run. Do this with 1 goal that
wraps the vanilla goal, or with a filter on `Wolf.setTarget`. Decide in the design. Mixins stay thin: the rules live
in a plain class `WolfPersonality`.

- A filter on the target is the simplest: one rule, `allows(wolf, target, reason)`. The reason is one of `OWNER_HURT`,
  `OWNER_HURT_BY`, `COMMAND`, `HURT_BY`, `PROXIMITY`. A filter on `Wolf.setTarget` covers all vanilla goals, so the
  Creeper rule holds for `HurtByTargetGoal` too.
- The tiny slime rule belongs to the gallant check of `allows`: refuse a size 1 slime for gallant. A magma cube is a
  subclass of the slime class, so the check must exclude it. Aggressive
  and the other personalities do not refuse it.
- The Creeper rule is the first check of `allows`. The vanilla `wantsToAttack` is the second.
- The vanilla reasons map to the owner command (`OwnerHurtTargetGoal`) and to owner protection
  (`OwnerHurtByTargetGoal`).
- New goals (gallant and aggressive scan, timid flight) need a goal each. Use a 20 tick scan.
- Priority between candidates. The scan sorts the hostile mobs in range by the rank of their target. Gallant: the
  owner, then the wolf itself, then an ally. Aggressive: the wolf itself, then the owner, then an ally, then no target.
  Inside one rank, the nearest mob wins. The rank is a function of the personality, `WolfPersonality.rank(wolf, mob)`.
- The priority also holds against the current target. A wolf that fights a mob of a lower rank switches to a mob of a
  higher rank when the scan finds one. It does not switch inside one rank.

## How the player sets it

Open question. The options:

- A button in the wolf screen (a client with the mod) and a row in the plain menu (a client without the mod). The
  plain menu has fixed slots, so the row needs a slot design.
- An item that the wolf takes, as the chest does.
- A command `/wolfarmor personality <value>` for the looked-at wolf, with the owner as the only user.
- Appended as a status to the inventory title (e.g. "Lobo (Timid)")

## Display

- The name of the wolf for a client without the mod may show the personality. Decide in the design.
- A client with the mod shows the personality in the stats panel.

## Open questions

- Does the cautious wolf fight a skeleton that hurts the owner, or only a skeleton that stands within reach? This
  spec assumes the wolf never targets a skeleton, so it stays with the owner. The timid wolf never targets one.
- Amendment: timid and cautious wolves can be commanded to fight passive mobs. Is a command against a hostile mob
  refused for both? This spec assumes yes. Confirm.
- The meaning of "ally" for the gallant wolf.
- Does the personality change with the wolf hunger or with the level of damage?
- Does the wolf with a spear (see `WolfSpearGoal`) keep its distance for every personality? This spec assumes yes.
- The way to set the personality (see above).
- A config value to turn the feature off.

## Tests

- `WolfPersonality.allows`: every personality and every reason, against a Creeper (always refused), a hostile mob, a
  passive mob, a player, a tiny slime (refused for gallant only) and a tiny magma cube (not refused).
- An aggressive wolf refuses a calm zombified piglin for `PROXIMITY` and accepts an angry one. It accepts a calm one
  for `COMMAND` and for `HURT_BY`.
- The tag `wolfarmor:aggressive_wolf_does_not_initiate_attack` holds the Creeper, the warden, the wither, the ender
  dragon, the elder guardian and the piglin. An aggressive wolf refuses a tagged mob for `PROXIMITY` only.
- The tag `wolfarmor:gallant_wolf_does_not_initiate_attack` holds the Creeper, the warden, the wither, the ender
  dragon, the elder guardian, the piglin and the iron golem. A gallant wolf skips a tagged mob in its scan.
- The tag `wolfarmor:timid_wolf_does_not_evade` is empty. A timid wolf does not run from a tagged mob, or from a tiny
  slime.
- `WolfPersonality.rank`: a gallant wolf ranks a mob that targets the owner above a mob that targets the wolf. An
  aggressive wolf ranks them the other way. Both rank a mob with no target last, and gallant refuses it.
- Save and load of the personality in `WolfData`.
- In game: a timid wolf runs from a zombie and fights when cornered. A cautious wolf stands by until the owner is hit.
  A gallant wolf attacks a skeleton that shoots the owner at 16 blocks. An aggressive wolf attacks a zombie at 16
  blocks. No wolf attacks a creeper.
