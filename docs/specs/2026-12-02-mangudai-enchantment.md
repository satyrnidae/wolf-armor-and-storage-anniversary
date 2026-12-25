# Mangudai enchantment: a rider that shoots from the wolf

Status: draft. Scope: datagen (enchantment, tags, lang), server code, client code, resource pack.

## Goal

A bow, a crossbow, a spear or a trident with the Mangudai enchantment gives the wolf a rider. The rider is a small
skeleton on the back of the wolf. It shoots at the targets of the wolf. It is not a real entity.

## Rules

- The mod registers nothing in a game registry. Mangudai is a data-driven enchantment from datagen. A client
  without the mod must join. The enchantment name uses a `translate` component with a `fallback` text.
- The rider has no entity id on the server, no AI and no save data. It is state of the wolf, as the display rig is.
- Only 1 rider for each wolf.
- A pup has no rider.

## Main hand rule

The weapon of the rider is the main hand item of the wolf.

- The main hand slot of both menus (`WolfMenu`, `PlainWolfMenu`) accepts every bow and crossbow. The off hand slot
  refuses them.
- Shift click moves a bow or a crossbow to the empty main hand slot.
- A bow or a crossbow in the main hand always shows on the back, because it has no mouth model.
- A spear or a trident in the main hand shows on the back with the Mangudai enchantment. Without it, the wolf holds it
  in the mouth.
- `DisplayItems.of` takes the slung item from the main hand first and then from the plain chest.

## The enchantment

- Id: `wolfarmor:mangudai`. Max level 1. It has no effect on a player. It works only in a wolf.
- Items: tag `wolfarmor:enchantable/mangudai` = bow, crossbow, trident and the tag `minecraft:spears`. Datagen writes
  the tag and the enchantment.
- Exclusive set: Loyalty and Riptide. Both conflict with Mangudai, because the rider throws the trident and the
  trident must stay in the hand of the rider. Datagen writes the exclusive set tag.
- It is not in the tag `in_enchanting_table`, because it is too strong for the table. It is in the tags `treasure` and
  `tradeable`. The `min_cost` and `max_cost` fields stay in the enchantment for a data pack that adds it to the table.

## When the rider appears

The source item is the main hand item, if it has Mangudai. The search never reads the chest.

- The rider appears if the wolf has a source item, a target and no shield, and no real passenger rides it.
  The wolf must stand, and it must be an adult. The `mangudai` config option must be on.
- The rider uses the ammo rules below. If a bow or a crossbow has no ammo, the rider does not appear.
- A spear or a trident needs no ammo.
- A meal puts the food in the main hand and the weapon in the stash. The rider is away during a meal.
- A copper chest or an ender chest does not change these rules.
- The source item does not show as the slung item or the mouth item while the rider exists. The rider holds it.
  The first back item of the plain chest then shows as normal.

## When the rider goes away

The rider goes away with a puff of soul particles at the place of the rider when:

- The wolf has a shield. The shield shows as normal. The rider returns when the shield is gone.
- The wolf sits (`wolf.isInSittingPose()`). The rider returns when the wolf stands.
- A real entity rides the wolf (`wolf.isVehicle()`, for example from `/ride` or another mod). The rider returns when
  the wolf has no passenger.
- The wolf has no ammo.
- The source item breaks.
- The source item leaves the main hand, or a meal starts.
- The wolf has no target for about 5 seconds (100 ticks, 20 more or less).

After a dismissal, the search for a source item runs again when the rules above allow a rider.

## Soul particles

While the rider exists, it sometimes emits soul particles.

- The server sends `ParticleTypes.SOUL` with `ServerLevel.sendParticles`. All players see it, with or without the
  mod, because it is a vanilla particle.
- Each tick has a chance of 1 in 20 to emit 1 particle. The particle starts at a random point on the body of the
  rider, with a small upward speed. Tune the chance by eye.
- The rider emits no particle while the wolf is invisible.

## Shooting

The projectile starts at the eyes of the rider, as for a skeleton, not at the mouth of the wolf. The aim is from the
eyes of the rider to the target. The rider uses the target of the wolf, and it shoots only if the target is in line of
sight.

| Source   | Projectile               | Ammo                                 | Pose of the rider                    |
|----------|--------------------------|--------------------------------------|--------------------------------------|
| bow      | arrow                    | arrow in the off hand or plain chest | skeleton bow pose, draws and fires   |
| crossbow | arrow or firework rocket | ammo in the off hand or plain chest  | skeleton crossbow pose, loads, fires |
| spear    | none, the rider thrusts  | none                                 | spear charge                         |
| trident  | thrown trident           | the trident itself, returns at once  | trident above the head, as Drowned   |

- The off hand comes first. Then the first fitting stack of the plain chest comes. A copper chest or an ender chest is
  never a source. A bow skips a rocket in the off hand and reads the plain chest.
- Arrows and the tipped arrow effects come from the real stack. The arrow keeps its potion effects.
- Infinity: a bow with Infinity needs at least 1 arrow, as for a player. A shot does not use the arrow.
  The supply stays the same. A spectral arrow or a tipped arrow still uses the ammo it needs, as vanilla does.
- Multishot: a crossbow fires 3 arrows and costs 1 arrow, as for a player.
- Infinite trident: the rider throws the trident and does not lose it. The thrown trident is a visual and a hit
  only. A player cannot pick it up. It does not drop an item.
- Ammo cost: take 1 projectile from the off hand or the plain chest for each shot that costs ammo. The menu updates.
- Durability: each shot costs durability from the source item, as for a player. Unbreaking applies.
- The shot has the owner set to the wolf, so the damage and the aggro rules are the rules of the wolf.

## Enchantments that stack

The enchantments of the source item change the shot. Use the vanilla components and effects of the item, so the
rule is the same as for a player.

- Bow: Power, Punch, Flame, Infinity, Unbreaking, Mending (Mending does not repair the item here, so skip it).
- Crossbow: Multishot, Piercing, Quick Charge, Unbreaking.
- Trident: Impaling, Channeling, Unbreaking. Impaling and Channeling use the vanilla rules for a thrown trident.
- Quick Charge shortens the load time of the rider.

Open question: which of Power, Punch and Flame apply to the thrown arrow when the arrow comes from a mob call? See
the design.

## The rider on a client with the mod

- A render layer on the wolf draws a baby skeleton model with `mangudai/skeleton_baby.png`. The model is
  `src/main/resources/models/mangudai_riders/baby_skeleton.bbmodel`. It is a standing humanoid with the groups head,
  body, 2 arms and 2 legs. The game poses it. The texture is 64 x 64.
- The rider sits on the back, behind the shoulders, and it turns its head and aims with the wolf.
- The rider has a humanoid sitting pose: the body is upright, the legs point forward and bend at the hips, and
  the legs hang over the sides of the wolf. The legs do not animate.
- The arms use the bow pose, the crossbow pose or the raised trident pose.
- The layer needs the pose of the rider: none, idle, drawing, charged, fired. The server sends it in
  `WolfDisplayPayload`, or in a new payload. Decide in the design.
- The layer uses the vanilla skeleton arm poses (`AnimationUtils` and the bow hold). The held item shows in the
  hand of the rider.

## The rider on a client without the mod

- The rider is an item display approximation. It uses a custom item model, as the chest pack does: a chest item with
  `item_model` `wolfarmor:mangudai_rider`, `tooltip_display` hidden. Datagen writes the model with the boxes of
  `RiderBoxes`, and the texture is `entity/wolf/mangudai/skeleton_baby.png`, used directly through the item atlas.
- The item model has the arms and the legs fixed. The legs lie forward on the back of the wolf.
- The rider can only swivel. The entity changes its yaw to the aim of the wolf. It has no arm animation.
- The held item shows as a second item display in the hand place of the rider (bow, crossbow or trident), with
  `WolfPlacement` for the pose.
- The rider uses the same rig as the other display entities (`DisplayRig`): a new slot `RIDER`, and a slot
  `RIDER_ITEM`. The rig sends the rider only to players without the mod.
- The puff of smoke is a normal particle packet and it reaches all players.
- The source item does not show in the slung slot or the mouth slot of the rig while the rider exists. This keeps
  both kinds of client the same.

## Server logic

- A class `Mangudai` holds the rules. `MangudaiState` holds the kind, the phase and the timers of the rider. It is
  transient and the wolf data does not save it.
- A tick hook checks the rules above once each second, and runs the shot logic each tick while a target exists.
- The shot cooldown follows the rules of the item: bow draw time, crossbow load time with Quick Charge, trident
  throw delay.
- Mixins stay thin. The hook uses the existing wolf tick mixin.

## Limits

- The rider does not take damage and it cannot be targeted. The wolf takes the hits.
- No glow outline on the rider display.
- A client without the resource pack sees a plain chest in place of the rider.

## Open questions

- Which enchantments transfer to the arrow of a mob shot? Power and Punch need a manual copy.
- Should the rider shoot while the wolf is on a leash?
- Does the rider need its own tamed owner rule (do not shoot the owner or other wolves of the owner)?
- Packet budget: the rider adds 2 entities for each wolf with a rider.
- Loot tables and trades: should the enchantment appear there, or only in the full power table?
- A name for the rider model slot in `WolfPlacement`: the back position of the rider (between the shoulders, above
  the back item layer).

## Tests

- Datagen: the enchantment, the item tag and the exclusive set exist. Loyalty and Riptide are in the exclusive set.
- `Mangudai`: the source is the main hand item only; dismissal on shield, no ammo, break and removal.
- Ammo: the off hand comes before the plain chest. A bow with Infinity needs 1 arrow and does not use it. With no arrow,
  the rider goes away. A crossbow with Multishot takes 1 arrow and fires 3. An infinite trident stays in the hand.
- Rig: slot list with a rider, with a rider and a shield (no rider), and with no source (no rider).
- In game, with and without the mod: the rider appears, aims, shoots from its eyes, and goes away with smoke on a
  shield, on no ammo and on a break.
- Render: a main hand bow or crossbow shows on the back. A spear or a trident shows on the back with the enchantment.
