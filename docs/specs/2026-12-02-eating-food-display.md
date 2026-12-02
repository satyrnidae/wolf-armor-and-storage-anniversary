# Show food in the mouth while a wolf eats from the ground

Status: deferred. Write the design later. This file keeps the idea and the facts that were found.

## Goal

A wild wolf, a pup, or a tamed wolf with an empty main hand shows the food in its mouth while it eats an item that
lay on the ground. Today the player sees the wolf stand still and eat nothing.

## Facts

- `WildWolfFoodGoal` picks the item up and holds the eaten stack in a private field, `eating`. The stack is never in
  the main hand of the wolf, so no render layer and no display entity can see it.
- The meal lasts `EAT_TICKS`, 24 ticks. The goal ends the meal early in `stop()`, and `finish()` always runs.
- The goal runs for a wild wolf when `WolfConfig.hunger` is on, and for a tamed wolf when auto eat is on and its main
  hand is empty. A pup is a wolf, so the same goal applies.
- `WolfMouthItemLayer` already draws a pup with the scale 0.75. It reads the item from the main hand, through
  `WolfExtras`. A wild wolf has no chest and no stash.
- The display entity spec (`2026-12-02-display-entity-sync.md`) shows the mouth item to clients without the mod. It
  also reads the main hand, so one change can serve both client types.

## Idea

- Put the food in the main hand of the wolf for the length of the meal, and clear it when the meal ends.
- Alternative: keep a transient field on the wolf data (not saved), and let the render state sync and the display
  entity rig read it before the main hand. This avoids all rules of a real held item.

## Risks to check in the design

- A real main hand item can drop when the wolf dies. Set the drop chance to 0 for the food, or use the transient
  field.
- A save during the meal must not keep the food. Clear it on save, or use the transient field.
- A tamed wolf must not treat the food as a weapon swap. `data.swapped` and the stash must stay unused.
- Another mod may read the main hand of a wild wolf.
- The wild wolf must also show a baby pose and scale. Check the layer for a pup, and the left handed mirror.

## Tests

- A wild wolf that eats shows the food for 24 ticks, then shows nothing.
- A stopped meal clears the food at once.
- A pup shows the food at the pup scale.
- A save and a load during a meal leave the main hand empty.
