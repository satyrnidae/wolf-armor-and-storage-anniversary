# Battlement enchantment: a rider that shoots from the wolf

Status: draft. Scope: datagen (enchantment, tags, lang), server code, client code, resource pack.

## Goal

A bow, a crossbow or a trident with the Battlement enchantment gives the wolf a rider. The rider is a small skeleton
on the back of the wolf. It shoots at the targets of the wolf. It is not a real entity.

## Rules

- The mod registers nothing in a game registry. Battlement is a data-driven enchantment from datagen. A client
  without the mod must join. The enchantment name uses a `translate` component with a `fallback` text.
- The rider has no entity id on the server, no AI and no save data. It is state of the wolf, as the display rig is.
- Only 1 rider for each wolf.
- A pup has no rider.

## Main hand rule

A wolf cannot hold a bow or a crossbow in the main hand. This applies to all bows and crossbows, not only to
Battlement items.

- A bow and a crossbow can live only in the chest. The main hand slot and the off hand slot of both menus
  (`WolfMenu`, `PlainWolfMenu`) refuse them in `mayPlace`.
- A bow or a crossbow in a hand of an old wolf moves to the chest, or drops if the chest is full. Run the check
  when the wolf loads and when the menu opens.
- Shift click must skip both hand slots for these items.
- A trident stays allowed. The wolf holds it in the mouth.
- The slung item rule of `WolfDisplay.of` and the mouth rule of `DisplayRig` and `WolfRendererMixin` lose the
  bow and crossbow case for the hands. The slung item comes from the chest.

## The enchantment

- Id: `wolfarmor:battlement`. Max level 1. It has no effect on a player. It works only in a wolf.
- Items: tag `wolfarmor:battlement_items` = bow, crossbow, trident. Datagen writes the tag and the enchantment.
- Exclusive set: Loyalty and Riptide. Both conflict with Battlement, because the rider throws the trident and the
  trident must stay in the hand of the rider. Datagen writes the exclusive set tag.
- It appears only in an enchanting table with full power (15 bookshelves). The top slot costs 30 levels. The
  enchantment has a minimum cost of 30, so no lower slot offers it. The enchanting table adds a random change to
  the power of a slot, based on the enchantability of the item. The design must check that the top slot always
  offers the enchantment for a bow, a crossbow and a trident, and may need a lower minimum cost to make sure of it.
- It is in the tag `in_enchanting_table`, so the table can offer it. Decide the weight and the loot rules in the
  design.

## When the rider appears

The source item is the first item with Battlement. The search order is the main hand (a trident only), then the
chest slots. A bow or a crossbow is always in the chest. The order is the order of `WolfDisplay.of`.

- The rider appears if the wolf has a source item, no shield, no real passenger, and the wolf stands, and the wolf is an adult.
- The rider uses the ammo rules below. If the wolf has no ammo, the rider does not appear.
- A source item in the chest or in a hand does not matter for the rule. The first one wins.
- The source item does not show as the slung item or the mouth item while the rider exists. The rider holds it.
  The first back item of the chest then shows as normal (the next bow, crossbow or tool in the order).

## When the rider goes away

The rider goes away with a puff of smoke at the place of the rider when:

- The wolf has a shield. The shield shows as normal. The rider returns when the shield is gone.
- The wolf sits (`wolf.isInSittingPose()`). The rider returns when the wolf stands.
- A real entity rides the wolf (`wolf.isVehicle()`, for example from `/ride` or another mod). The rider returns when
  the wolf has no passenger.
- The wolf has no ammo.
- The source item breaks.
- The source item leaves the wolf: it moves out of the inventory, or a player takes it.
- A better source item does not replace a working rider. The rider changes only when the old source goes.

After a dismissal, the search for a source item runs again at the next tick.

## Soul particles

While the rider exists, it sometimes emits soul particles.

- The server sends `ParticleTypes.SOUL` with `ServerLevel.sendParticles`. All players see it, with or without the
  mod, because it is a vanilla particle.
- Each tick has a chance of 1 in 20 to emit 1 particle. The particle starts at a random point on the body of the
  rider, with a small upward speed. Tune the chance by eye.
- The rider emits no particle while the wolf is invisible.

## Shooting

The projectile starts at the hand of the rider, not at the mouth of the wolf. The aim is from the hand of the rider
to the target. The rider uses the target of the wolf, and it shoots only if the target is in line of sight.

| Source   | Projectile                | Ammo                                | Pose of the rider                    |
|----------|---------------------------|-------------------------------------|--------------------------------------|
| bow      | arrow                     | arrow in the chest, or free (Infinity) | skeleton bow pose, draws and fires |
| crossbow | arrow or firework rocket  | ammo in the chest, or free (Infinity)  | skeleton crossbow pose, loads, fires |
| trident  | thrown trident            | the trident itself, returns at once    | trident above the head, as Drowned   |

- Arrows and the tipped arrow effects come from the real stack in the chest. The arrow keeps its potion effects.
- Infinity: a bow shoots without ammo cost, as for a player. A bow with Infinity needs no arrow in the chest. A
  spectral arrow or a tipped arrow still uses the ammo it needs, as vanilla does.
- Multishot: a crossbow fires 3 arrows and costs 1 arrow, as for a player.
- Infinite trident: the rider throws the trident and does not lose it. The thrown trident is a visual and a hit
  only. A player cannot pick it up. It does not drop an item.
- Ammo cost: take 1 arrow from the chest for each shot that costs ammo. The ammo goes through the inventory of the
  wolf, so the menu updates.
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

- A render layer on the wolf draws a baby skeleton model with `battlement_rider.png`. The model is
  `battlement_enchant_model.jem` (OptiFine JEM, easier to parse; the `.bbmodel` holds the same boxes). Parts: head
  with a hat box, body, 2 arms, 2 legs. The texture is 64 x 64.
- The rider sits on the back, behind the shoulders, and it turns its head and aims with the wolf.
- The rider has a humanoid sitting pose: the body is upright, the legs point forward and bend at the hips, and
  the legs hang over the sides of the wolf. The legs do not animate.
- The arms use the bow pose, the crossbow pose or the raised trident pose.
- The layer needs the pose of the rider: none, idle, drawing, charged, fired. The server sends it in
  `WolfDisplayPayload`, or in a new payload. Decide in the design.
- The layer uses the vanilla skeleton arm poses (`AnimationUtils` and the bow hold). The held item shows in the
  hand of the rider.

## The rider on a client without the mod

- The rider is an item display approximation. It uses a custom item model, as the chest pack does: a chest item
  with `item_model` `wolfarmor:battlement_rider`, `tooltip_display` hidden. Datagen writes the model with the
  boxes of the bbmodel, and the texture is `battlement_rider.png`.
- The item model has the boxes of the JEM, with the legs fixed in the sitting pose.
- The rider can only swivel. The entity changes its yaw to the aim of the wolf. It has no arm animation.
- The held item shows as a second item display in the hand place of the rider (bow, crossbow or trident), with
  `WolfPlacement` for the pose.
- The rider uses the same rig as the other display entities (`DisplayRig`): a new slot `RIDER`, and a slot
  `RIDER_ITEM`. The rig sends the rider only to players without the mod.
- The puff of smoke is a normal particle packet and it reaches all players.
- The source item does not show in the slung slot or the mouth slot of the rig while the rider exists. This keeps
  both kinds of client the same.

## Server logic

- A class `Battlement` holds the state of the rider for a wolf: the source stack, the pose, the cooldown. It is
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
- `Battlement`: source choice by the search order; dismissal on shield, no ammo, break and removal.
- Ammo: a bow with Infinity takes no arrow. A crossbow with Multishot takes 1 arrow and fires 3. An infinite trident
  stays in the hand.
- Rig: slot list with a rider, with a rider and a shield (no rider), and with no source (no rider).
- In game, with and without the mod: the rider appears, aims, shoots from its hand, and goes away with smoke on a
  shield, on no ammo and on a break.
