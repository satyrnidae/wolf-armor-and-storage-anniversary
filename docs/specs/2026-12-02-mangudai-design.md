# Mangudai enchantment: design

Status: built, not tested in game. The spec is `2026-12-02-mangudai-enchantment.md`. This file picks the approach, lists
the classes, and fixes the numbers. Steps 1 to 5 of the order of work are in the code. Step 6 (in game checks and
tuning) is open. The numbers that need tuning by eye are in `WolfPlacement` (the rider block) and `MangudaiRiderModel`.

## Facts from the 26.3 source

- A mob shot is a call to `performRangedAttack(target, power)`. The projectile leaves with speed 1.6 and the
  uncertainty of `rangedAttackUncertainty(level)`. The aim adds `distance * 0.2` to the height of the target.
- Skeleton (`AbstractSkeleton` and `RangedBowAttackGoal`): the draw lasts 20 ticks. The wait after a shot is 20 ticks on
  Hard and 40 on other difficulties. The attack radius is 15. The power is always `BowItem.getPowerForTime(20) = 1.0`.
  The arrow comes from `ProjectileUtil.getMobArrow(mob, projectile, power, weapon)`, and `power` scales its damage.
- Drowned (`DrownedTridentAttackGoal`, a `RangedAttackGoal` with interval 40 and radius 10): 1 throw each 40 ticks.
  The throw makes a `ThrownTrident` from the main hand stack, with speed 1.6.
- Pillager (`RangedCrossbowAttackGoal`, radius 8): the state goes UNCHARGED, CHARGING, CHARGED, READY_TO_ATTACK. The
  charge lasts `CrossbowItem.getChargeDuration(stack, mob)` ticks (25, less with Quick Charge). Then the mob waits
  `20 + random(20)` ticks, then it shoots with `performCrossbowAttack(mob, 1.6F)`. The charge sets
  `setChargingCrossbow(true)`, which is what the pose of the arms reads.
- `RangedAttackGoal` (snow golem, witch, drowned) has the closeness rule that the spec asks for: the wait after a
  shot is `lerp(distance / radius, min, max)`, and the power is `clamp(distance / radius, 0.1, 1.0)`. A vanilla
  skeleton does not use it. The design applies this rule to the bow, with min 20, max 40, radius 15.
- Public helpers that a wolf can call: `EnchantmentHelper.processAmmoUse` (Infinity gives 0),
  `processProjectileCount` (Multishot), `processProjectileSpread`, `getPiercingCount`, `onProjectileSpawned`,
  `CrossbowItem.getChargeDuration`, `ItemStack.hurtAndBreak(int, ServerLevel, ServerPlayer, Consumer)`.
  `ProjectileWeaponItem.shoot` is protected, so the wolf spawns the projectiles itself.
- Vanilla skeletons already avoid wolves (`AvoidEntityGoal` within 6 blocks). This does not change the design.

## Decisions

| # | Topic        | Decision                                                                                        |
|---|--------------|-------------------------------------------------------------------------------------------------|
| 1 | State        | `MangudaiState` in `WolfData`, transient (not saved). A plain class `Mangudai` holds the rules. |
| 2 | Tick         | One call from the existing `aiStep` hook of `WolfMixin`: `Mangudai.tick(wolf, level, data)`.    |
| 3 | Shooting     | No `Goal`. The rider does not move the wolf. A goal would take the MOVE and LOOK flags.         |
| 4 | Target       | `wolf.getTarget()`. The rider shoots only if the shot line is clear of the owner and allies.    |
| 5 | Source stack | The main hand stack. The check runs each 20 ticks, and at once on change.                       |
| 6 | Server data  | The server finds everything. A client with the mod gets a pose payload. The rig does the rest.  |
| 7 | Enchantment  | Datapack JSON from datagen. No registry code. Tags for the items and the exclusive set.         |

### 1. State (`MangudaiState`)

Fields: `kind` (NONE for no rider, BOW, CROSSBOW, TRIDENT, SPEAR), `phase`, `phaseStart` (game time), `phaseLength`
(ticks), `shots` (the count since the rider appeared), the check and grace timers, the look angles and the last state
sent. No field names a chest slot. A save does not write it. A load starts with no rider, and the first check makes one.

### 2. Search and the rules of presence

`Mangudai.find(wolf, data, level)` returns the main hand item as the source, or null. The chest is never searched. The
item must be a bow, a crossbow, a spear or a trident with the enchantment `wolfarmor:mangudai`. The check is
`EnchantmentHelper.getItemEnchantmentLevel(holder, stack)`, and the holder comes from the registry access of the level.
A meal (`data.swapped`) gives no source, because the weapon is in the stash.

The rider exists if all of these hold: a source, an adult wolf, not sitting, no shield, no real passenger
(`isVehicle()`), the config allows it, a target (`wolf.getTarget()` is alive), and ammo (below). A change from yes to
no is a dismissal: `SOUL` particles at the rider, and the state resets. A wolf with no target gets no rider. A rider
that loses its target stays for 80 to 120 ticks. The target, the sitting pose, the shield and the meal checks run each
tick. The source and ammo checks run each 20 ticks, and also when `MangudaiState.dirty` is set. A change of the plain
chest (`ChestInventory.setChanged`) sets it.

An enchanted main hand item gives a rider. An older rule (`Mangudai.armed`) stopped the rider for that item, and the
code no longer has it.

### 3. Ammo (`MangudaiAmmo`)

| Kind     | Ammo needed                                                    | Cost of a shot                                             |
|----------|----------------------------------------------------------------|------------------------------------------------------------|
| bow      | 1 arrow in the off hand or the plain chest, also with Infinity | `processAmmoUse(level, weapon, ammo, 1)`; Infinity gives 0 |
| crossbow | 1 arrow or rocket there, also with Infinity                    | the same; Multishot fires 3 and still costs 1              |
| spear    | none                                                           | none; the rider thrusts                                    |
| trident  | none                                                           | none; the thrown trident is a copy and cannot be picked up |

- The off hand stack is the ammo, if the weapon accepts it. Else the first fitting stack of the plain chest is the ammo.
  A copper chest or an ender chest is never a source. A tipped arrow keeps its effects, because the wolf passes the real
  stack (a copy with count 1) to `getMobArrow`.
- With Infinity, the wolf still needs 1 arrow. The shot uses that arrow type and does not remove it.
  With no arrow, the rider goes away.
- Pickup follows the arrow type, as for a player. A player can pick up any arrow, except an arrow of an Infinity
  shot and an extra arrow of a Multishot shot. These two have `pickup = CREATIVE_ONLY`. Every other arrow of the
  rider has `ALLOWED`. The thrown trident has `DISALLOWED`: nobody can pick it up.
- Durability: each shot costs 1 durability: `stack.hurtAndBreak(1, level, null, onBreak)`. The callback is the
  dismissal for "the tool breaks", and it plays the break sound at the wolf. Unbreaking applies in that method.

### 4. Fire speed per kind

All numbers are in ticks. The constants live in `MangudaiTiming`.

| Kind     | Cycle                                                                                                    |
|----------|----------------------------------------------------------------------------------------------------------|
| trident  | Raise the trident above the head, throw, then wait 40 ticks. Same as Drowned.                            |
| crossbow | Reload for `getChargeDuration` ticks (the reload animation), hold 20 + random(20), shoot. Like Pillager. |
| bow      | Draw 20 ticks, release, wait `lerp(d / 15, 20, 40)` ticks. Power `clamp(d / 15, 0.1, 1.0)`.              |

- `d` is the horizontal distance from the rider to the target, taken at the time of the release.
- The range limit is the radius of the vanilla mob: bow 15, crossbow 8, trident 10. They are constants, so tuning is
  easy. The wolf moves as in vanilla and the rider shoots when the target is in range and the line is clear.
- Power below 1.0 scales the damage in `getMobArrow`. The speed of the arrow stays 1.6.
- Quick Charge shortens the crossbow reload through `getChargeDuration`. The hold time does not change.
- Multishot: the count from `processProjectileCount` (3), and the spread from `processProjectileSpread`. Piercing from
  `getPiercingCount`. Power, Punch and Flame: `getMobArrow` calls `setEnchantmentEffectsFromEntity` with the weapon, so
  the enchantments of the source stack apply. Check Punch and Flame in a test with a real bow.
- Channeling and Impaling work through the trident stack that the thrown trident holds.

### 5. Origin and aim

The projectile starts at the eyes of the rider, as for a skeleton. A vanilla mob spawns its arrow at its own eye
height minus 0.1. The eye point is the `riderEye` point of `WolfPlacement`: the head of the seated rider, above the
back of the wolf, at the yaw of the head of the wolf. The arrow, the trident and the rocket all start there. The rider
turns its head to the target, so the eye point and the aim vector agree. The aim vector goes from the eye point
(minus 0.1 in height) to the point 1/3 down the target (`target.getY(0.3333)`) plus `distance * 0.2` of lift, as the
vanilla mobs do.

The shot check: a ray from the origin to the target. If the first entity on the ray is the owner, a tamed pet, or a
wolf of the owner, or if a block is in the way, the rider holds the shot and tries again next tick.

### 6. Sync to clients

- Clients with the mod get `MangudaiPayload(wolfId, kind, phase, phaseStart, phaseLength)` when the state changes, and
  `kind = NONE` on dismissal. The client keeps the state in `ClientMangudaiStore` (as `ClientChestStore`) and the layer
  plays the animation from the game time. This costs 1 small packet for each phase change. A wolf with a bow sends about
  1 packet each second.
- The aim of the model on the client is the head yaw and pitch of the wolf. The wolf looks at its target in a fight.
  If the shot aim differs, the model is slightly off. This is a known limit.
- Clients without the mod get display entities through `DisplayRig` (below).
- `DisplayItems.of` reads `data.mangudai.present()`, so the back does not show the source item while the rider holds it.

### 7. Clients with the mod: the layer

- `MangudaiRiderModel`: an `EntityModel`, built from the boxes of `RiderBoxes`. The riders come from the files in
  `src/main/resources/models/mangudai_riders`, except the drowned. Parts: head, body, 2 arms, 2 legs. The legs are fixed
  in the sitting pose (about 90 degrees forward, bent at the hips, a small outward turn so they hang over the sides of
  the wolf).
- `WolfMangudaiLayer`: draws the model on the back of the wolf, and the held item in the hands of the rider through
  the item render state. The anchor is the body part of the wolf, as the chest and the back item layers use.
- The arm poses come from the vanilla skeleton model, copied as math: bow draw (arms forward, the left arm bent at
  the draw), crossbow charge, crossbow hold, trident raise (right arm up, as the Drowned). The reload animation is the
  charge: the crossbow arm goes down and comes up over `phaseLength`. The bow draw moves the string hand back.
- The held item uses the same use properties as a mob: the layer calls `ItemModelResolver` with a living entity whose
  use state matches the phase. The server sets no use state on the wolf. So the layer builds the item state from the
  stage of the phase instead. See "Open points" 3.

### 8. Clients without the mod: the rig

`DisplayRig` gets 2 slots: `RIDER` and `RIDER_ITEM`.

- `RIDER`: a chest item with `item_model = wolfarmor:mangudai_rider`. Datagen writes the item definition and the model
  with the boxes of `RiderBoxes`, with the arms and the legs fixed. The model uses the entity texture of the rider
  (`entity/wolf/mangudai/skeleton_baby.png` for a bow) through a single source of the item atlas. The matrix puts it on
  the back of the wolf (`WolfPlacement.rider`). The yaw is the head yaw of the wolf at 5 degree steps (the `HEAD_STEP`
  rule of the mouth item). The rider swivels only.
- `RIDER_ITEM`: the source item in the hand of the rider. A bow or a crossbow with the stage of the phase:
  `item_model` `wolfarmor:mangudai_bow_pull_0..2` and `wolfarmor:mangudai_crossbow_pull_0..2`, `_charged` and
  `_charged_firework`. Each definition points to the vanilla models (`minecraft:item/bow_pulling_N` and so on). The
  glint of the enchantment stays, because the stack is the real stack. A trident uses a copy of the vanilla special
  model for the held pose.
- Updates: a pose change sends set-entity-data, as for the other slots. A phase change is about 1 packet each second.
- A client without the resource pack sees a plain chest item. This is the known limit of the other slots too.

### 9. Datagen

`WolfJsonProvider` writes:

- `data/wolfarmor/enchantment/mangudai.json`: `description` as `{"translate": "enchantment.wolfarmor.mangudai",
  "fallback": "Mangudai"}`, `supported_items` `#wolfarmor:enchantable/mangudai`, `max_level` 1, `weight` 1, `slots`
  `["mainhand"]`, `exclusive_set` `#wolfarmor:exclusive_set/mangudai`, `anvil_cost` 8, no effects. The enchantment does
  nothing for a player.
- `min_cost` and `max_cost` for the full power table, in case a data pack adds the enchantment to the table. The top
  slot of a 15 shelf table costs 30. The enchantability of a bow, a crossbow and a trident is 1, so the modified level
  of the top slot is 31 times 0.85 to 1.15, that is 26.4 to 35.6. The second slot reaches at most about 24. Use
  `min_cost` 26 and `max_cost` 50. A table with 14 or 13 shelves offers it some of the time. This is fine for "almost
  full power". Check by a unit test of the cost function.
- `data/wolfarmor/tags/item/enchantable/mangudai.json` (bow, crossbow, trident),
  `data/wolfarmor/tags/enchantment/ exclusive_set/mangudai.json` (loyalty, riptide), and the `treasure` and `tradeable`
  tags in `data/minecraft/tags/enchantment/` (`wolfarmor:mangudai`). It is not in `in_enchanting_table`,
  `on_random_loot` or `non_treasure`.
- The rider item definitions of section 8 and the lang key `enchantment.wolfarmor.mangudai` in the pack.

### 10. Classes

| Class                                       | Package              | Job                                       |
|---------------------------------------------|----------------------|-------------------------------------------|
| `Mangudai`                                  | enchantment.mangudai | search, presence, tick, the shot logic    |
| `MangudaiState`                             | enchantment.mangudai | transient state in `WolfData`             |
| `MangudaiAmmo`                              | enchantment.mangudai | ammo search, cost, projectile spawn       |
| `MangudaiTiming`                            | enchantment.mangudai | the constants of section 4                |
| `MangudaiPayload`                           | network              | state sync to clients with the mod        |
| `ClientMangudaiStore`                       | client               | state on the client                       |
| `MangudaiRiderModel`, `MangudaiLayer`       | client               | model and layer                           |
| `ItemPlacement`                             | world.entity         | `rider`, `riderEye`, `riderItem` matrices |
| `DisplayRig` (2 slots)                      | world.entity         | the display entities                      |
| `DisplayItems`                              | gear                 | hide the source item while it rides       |
| `WolfEnchantmentProvider`                   | datagen              | enchantment                               |
| `MangudaiModelProvider`                     | datagen              | rider item definitions                    |

Mixins: the tick call goes into the `aiStep` hook of `WolfMixin`.

## Order of work

1. The main hand rule: `WolfMenu` and `PlainWolfMenu` refuse a bow and a crossbow in the hand slots; a load moves
   them to the chest; the display code loses the main hand case. Tests.
2. Datagen: the enchantment, the tags, the lang key. `runDatagen`. A test of the files and of the cost.
3. Server logic: state, search, ammo, timing, shots, dismissal, particles. Tests for the search order, the ammo
   cost, Infinity, Multishot, the fire speed constants and the dismissal rules.
4. The rig for clients without the mod: `WolfPlacement.rider`, the rider item models, the 2 slots.
5. The payload and the client layer for clients with the mod, with the animations.
6. In game checks, then tuning of the constants (eye point, leg pose, ranges).

Each step builds and passes `./gradlew compileJava test`. Step 1 can ship alone.

`2026-12-04-copper-chest-wolves.md` section 7 reverses step 1. The main hand accepts a bow and a crossbow, and the load
does not move them.

## Open points

Decided by the user: the distance rule of the bow (1), the pickup rule (2), the durability cost (5), the target rule
(4) and the friendly fire check (6). Only point 3 is open.

1. **Skeleton rule.** Decided: the bow uses the `RangedAttackGoal` rule.
2. **Pickup of arrows.** Decided: see the ammo section.
3. **Pull animation of the held item for a client with the mod.** The vanilla item model reads the use state of the
   holder. The wolf does not use the item, so the layer must pass its own pull value. The simplest way is a
   `ItemStackRenderState` update with a faked `ItemStack` that has `CHARGED_PROJECTILES` set for the crossbow, and a
   transform of the string for the bow. Decide in step 5 after a test of the model.
4. **Wolf aggro and the rider.** Decided: the rider shoots the target of the wolf only. With no target, the rider
   goes away in smoke.
5. **Durability.** Decided: each shot costs 1 durability.
6. **Friendly fire.** Decided: the rider holds a shot if the owner or an ally is on the line (section 5).
