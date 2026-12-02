# Mod compatibility: Jade, AppleSkin and Eating Animations

Status: draft. No code changes with this spec. The facts about the 3 mods below come from memory and must be checked
against the real API and the version for Minecraft 26.3 before the design.

## Goal

3 optional integrations. Each one shows or uses wolf state in a mod that the player may have installed.

- Jade: show the personality and the hunger of a wolf in the overlay of the looked-at entity.
- AppleSkin: show the saturation and the exhaustion of a wolf in the wolf screen and in the Jade overlay.
- Eating Animations: let a wolf trigger the eating animations for food.

## Rules

- All 3 integrations are optional. `fabric.mod.json` lists them under `suggests`, never under `depends`. The mod
  must start, and a vanilla client must join, without any of them.
- The code of each integration lives in its own package (`compat.jade`, `compat.appleskin`, `compat.eatinganimations`).
  No other class imports a class of these mods. The entrypoint of each mod loads the integration, so a missing mod
  never loads the classes.
- The mod does not bundle the other mods. The build uses `modCompileOnly`, and the datagen and the tests do not need
  them.
- A server option `WolfConfig` is not needed. The integrations are client side or follow the config of the mod
  (`hunger` off hides all hunger data).
- The personality value comes from the personalities spec (`2026-12-02-wolf-personalities.md`). Until that spec is
  built, the Jade line for the personality does not show.

## Data the integrations need

The state of a wolf lives on the server: `WolfData`, `WolfHunger` (level, saturation, exhaustion) and, later, the
personality. A client with the mod gets the hunger only when it opens the wolf screen (`OpenWolfGuiPayload`). A
client without the mod gets the hunger as the label (`FoodLabel`, `WolfName`).

Open question: how does the client of Jade get the data?

- Option A: the server data provider of Jade (`IServerDataProvider`). Jade must run on the server too. This is the
  normal way of Jade, and it needs no new payload, but the server needs Jade.
- Option B: a new payload `WolfStatsPayload` of this mod. The server sends the hunger, the saturation, the exhaustion
  and the personality to a modded client that looks at the wolf (the look check of `FoodLabel`), at most once each
  second. The Jade provider on the client reads the payload store. The server needs no Jade.
- Option B also helps AppleSkin and the wolf screen. Recommended, if Jade on the server is not wanted.

## Jade plugin

Jade API (check): a class with `@WailaPlugin` that implements `IWailaPlugin`, found by the `jade` entrypoint in
`fabric.mod.json`. An `IEntityComponentProvider` adds lines to the overlay of an entity.

- Register a provider for `Wolf`. It shows lines only for a tamed wolf of any owner, and only if `hunger` is on.
- Lines:
  - Hunger: a row of 10 drumsticks, the same as `WolfName.foodBar`, or the Jade progress element with the value.
  - Personality: the name of the personality, one line.
  - Saturation and exhaustion: if AppleSkin is present, see below.
- The overlay lines use translation keys with a fallback text (see the placeholder spec for the rule).
- The provider must not show the contents of the chest. It shows state that a player can already see on the label.
- A wolf with the label on (`display_entities`): the Jade row repeats the label. This is acceptable.
- Restored hunger preview: if the main hand of the player holds wolf food (`wolf.isFood(stack)`), the hunger row shows
  how much the food restores, in the style of AppleSkin: the drumsticks that the food adds are drawn lighter or
  flashing, and the saturation that it adds is drawn on the saturation row. The preview shows only for a wolf that
  needs food (`needFood`, or a food with `canAlwaysEat`), as `WolfActions.feed` accepts the food only then.
- The preview values are the values that `WolfActions.feed` applies. See the food values section.

## AppleSkin compatibility

AppleSkin API (check): the entrypoint `appleskin`, with `AppleSkinApi` and events: `FoodValuesEvent`,
`HUDOverlayEvent.Saturation`, `HUDOverlayEvent.Exhaustion`, `HUDOverlayEvent.HungerRestored`.

AppleSkin draws saturation and exhaustion for the player HUD only. It has no entity hook. The compatibility is
therefore a drawing of the same kind in the places of this mod:

- Wolf screen (`WolfStatsPanel`): draw a saturation row (the golden overlay of AppleSkin on the drumsticks) and an
  exhaustion bar. The exhaustion bar is under the hunger bar. It is a bar of dithered darkness that grows from the
  start of the row as the exhaustion rises. Use the textures and the helper `FoodHelper` of AppleSkin if the mod is
  present. Draw plain shapes of this mod if it is not present, or
  draw nothing. Decide in the design.
- Jade overlay: the same two elements, with the same rule. The exhaustion bar is under the hunger row.
- No food preview in the wolf screen. The preview is in the Jade overlay only, see the Jade section.
- The values: saturation is a float up to the food level. Exhaustion is a float up to 4.0 before it lowers the
  saturation (`WolfHunger.tick`). The length of the exhaustion bar is exhaustion / 4.0 of the width of the hunger
  bar. The bar is full when the next point of saturation is lost, and it empties when that point is lost.
  The server must send both values (see the data section).

## Food values

The nutrition and the saturation that a wolf gets from a food come from the food component of the item
(`DataComponents.FOOD`: `nutrition()` and `saturation()`). The wolf has no table of its own, and the mod adds none.
A modded food, or a food with a changed component, works with no change.

- The feed code (`WolfActions.feed`, `WolfAutoEat`) already reads the component. The rule is a requirement for the
  new code too: the preview reads the same two values and never a copy.
- Restored food level: `min(nutrition, MAX - level)`. New saturation: `min(saturation now + saturation of the food,
  new level)`. Added saturation: the new value minus the value now. This follows `WolfHunger.addStats`.
  Put the calculation in one method of
  `WolfHunger`, and let `feed` and the preview both call it, so the two cannot differ.

## Eating Animations compatibility

Eating Animations (check the real mod, the version and the API): a client mod that plays eating animations for
food. The goal is that a wolf that eats triggers the same animation.

- A wolf eats in 2 ways: a player feeds it (`WolfActions.feed`, instant) and it eats by itself (`WolfAutoEat`, from the
  chest, and `WildWolfFoodGoal`, from the ground). The deferred spec `2026-12-02-eating-food-display.md` covers the
  food in the mouth during the meal.
- The animation needs the food item and a time that it runs. The mod must give both: the stack and the length of the
  meal (24 ticks for the ground, the time of `WolfAutoEat` for the chest).
- Open questions, to answer from the API of the mod:
  - Does the mod work for any entity, or only for a player model? If only for the player, the wolf cannot use it
    and this item needs a different design (the render layer of this mod draws the bite).
  - Does the mod read the use state (`isUsingItem`) of a living entity, or does it need its own call?
  - Does it need the mod on the server?
- A possible way if the mod reads `LivingEntity.isUsingItem`: the wolf holds the food in the main hand during the
  meal (the idea in the eating food display spec), and the server starts the use of the item for the meal length.
  This changes the rules of the item use of the wolf and needs the risk check of that spec.

## Limits

- The 3 mods must have a build for Minecraft 26.3. If one has none, its integration waits.
- No integration changes the behavior of a wolf. They show data or play an animation only.
- A client without Jade, AppleSkin or Eating Animations sees no change.

## Tests

- Start the mod without the 3 mods: no class of a compat package loads, and no log error.
- The `WolfStatsPayload` codec (if option B): the round trip of the hunger, the saturation, the exhaustion and the
  personality.
- In game with Jade: the overlay of a tamed wolf shows the hunger row and the personality. An untamed wolf shows
  nothing from this mod.
- In game with AppleSkin: the wolf screen shows the saturation and the exhaustion, and they match the values that the
  server holds (`/data` on the wolf shows the saturation and the exhaustion).
- In game with Eating Animations: a fed wolf plays the animation, once for each meal.

## Open questions

- Jade data: option A or B?
- Does AppleSkin draw in this mod, or does this mod draw its own shapes when AppleSkin is absent?
- The look of the preview in the Jade overlay (lighter drumsticks or flashing, as AppleSkin does).
- Which versions of the 3 mods exist for 26.3, and does Eating Animations work for a wolf at all?
