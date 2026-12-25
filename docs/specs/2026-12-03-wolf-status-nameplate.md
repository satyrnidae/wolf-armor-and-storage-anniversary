# Wolf status under the name tag

Status: built. Compiles and unit tests pass. Not checked in the game.

## Goal

A tamed wolf shows its armor, health and hunger under its name tag. Players with the mod and players without the mod
both see it. The mod ports the behavior of the legacy mod and adds the new quarter hearts.

## Legacy behavior

Source: `wolf-armor-and-storage-1.12.2`, classes `RenderEventHandler` and `WolfRenderHelper`.

- Option: `stats_in_nameplate`, a client option. The default is off.
- Condition: the wolf is tamed, the wolf is the entity under the crosshair (`pointedEntity`), the distance is at most
  64 blocks, and the HUD is not hidden.
- Position: the wolf height plus 0.5 blocks, minus 0.25 blocks if the wolf sneaks. The stats face the camera.
- Offset: the stats start 22 units below the name tag if the wolf shows a name tag. Otherwise they start at 0. A unit
  is 0.01 blocks, so an icon of 9 pixels is 0.09 blocks wide.
- Depth: the stats draw through blocks. The depth test is off while they draw.
- Rows, top to bottom: armor (only if the wolf wears armor and the armor value is above 0), health, hunger (only if
  hunger is on).
- Hearts: 10 hearts in a row. More hearts for absorption go to rows above. The row distance is
  `max(10 - (rows - 2), 3)`.
- Effects: poison and wither change the heart sprite. Regeneration lifts 1 heart at a time. A wolf with 2 health or
  less shakes its hearts. A wolf with no saturation shakes its food icons at an interval from the food level.

## Current state

- A client without the mod sees the status in the name, see "Clients without the mod". The earlier design had a text
  display label above the wolf. The label is removed. See `NameRewrite`, `WolfName` and `NameSync`.
- A client with the mod sees no status in the world. It sees the stats panel of the wolf screen only.
- The wolf screen draws hearts with 4 health points each, 10 hearts in a row. The mod has the sprites for one quarter
  and three quarters in `wolfarmor:hud/heart/`. The vanilla sprites give the full and half hearts.

## Design

### Shared model

One class, `WolfStatus`, holds the rules. The server code, the client code and the tests all use it.

- A heart is 4 health points. The health hearts are `ceil(max_health / 4)`. The absorption hearts follow them, as
  `ceil(absorption / 4)`.
- The filled part of a heart is 0 to 4 quarters. Sprites: 4 is `full`, 3 is `three_quarters`, 2 is `half`, 1 is
  `one_quarter`, 0 is `container`. The kind prefix is `poisoned_`, `withered_` or `absorbing_` as in the wolf screen.
- Armor icons: 10 icons, 2 armor points each. Food icons: 10 icons, 2 food points each.
- The class returns plain data: the quarters of each heart, the armor and food values, and the effect kind. It has no
  game classes, so a unit test can run it.

### Clients without the mod

The server builds the name. The text uses atlas sprites from the `gui` atlas. The sprites for the quarter hearts need
the resource pack of the mod. A name tag has 1 line, so the status is one part of the name.

- Format: `[armor]x5 [heart]x10 [food]x7`. Each stat is a sprite, "x" and the value. A space separates the stats. The
  armor stat shows only if the armor value is above 0. The heart value is the health in hearts, rounded up. The food
  stat shows only if hunger is on. The heart sprite follows poison and wither.
- Name: the custom name of the wolf, then the status. A wolf with no custom name shows the status only.
- Items: if `display_entities` is off, the chest, weapon and off hand sprites go between the name and the status. If it
  is on, the items show on entities and the name has the status only.
- Visibility: the name keeps the real visibility of the custom name. Without a visible name, the name tag shows only
  while the player looks at the wolf, as for a name tag item.
- Sync: `NameSync` sends the name again when the values change. A change of the hearts alone sends at most once every
  5 ticks.
- Option: a server option `show_health` in the `common` section of `config/wolfarmor.yaml`, default true. It turns the
  hearts off.
- Option: a server option `status_in_nameplate` in the `common` section, default true. If false, a client without the
  mod sees no armor, hearts or food in the name.
- The text display label of the earlier design is removed.

### Clients with the mod

The client draws the stats. The server does not rewrite the name for this client.

- Option: the server option `status_in_nameplate` in the `common` section of `config/wolfarmor.yaml` also gates the
  stats of the client. The client reads its own copy of the file. The mod has no client config.
- Condition: the legacy condition. Use `EntityRenderDispatcher.crosshairPickEntity` for the wolf under the crosshair.
  Use the distance check of the name tag, 64 blocks, and `Options.hideGui`.
- Hook: a client mixin on the wolf renderer, after the name tag. It uses the name tag attachment point of the wolf. The
  name tag code of `EntityRenderer.submitNameDisplay` has an `offset` argument that the stats can use.
- Draw: the rows of the legacy mod, with the layout of the wolf screen for the hearts. Each icon is a quad with a
  sprite of the `gui` atlas. The quads draw through blocks. The container sprite goes under the fill sprite, so a part
  heart shows its empty part.
- Position: the stats are centered under the name tag. They start 22 units below it if the wolf shows a name tag.
- Data: the client has the health and the armor of the wolf. It does not have the food level, the saturation or the
  absorption. A new payload `WolfStatusPayload(wolfId, food, saturationTenths, absorption, effects)` goes to the players
  that track the wolf and have the mod. The server sends it when a value changes. The effects come from
  `ClientWolfEffects`.

## Files

- New: `WolfStatus`, `WolfStatusPayload`, `client/WolfStatusRenderer`, a client mixin.
- Changed: `WolfName` (hearts part), `NameRewrite`, `NameSync`, `DisplayRig` (label removed), `WolfConfig`
  (`show_health`), `WolfArmorClient` (payload receiver), the design spec.

## Open questions

- The client default. The legacy mod has it off. A new option that is on by default may suit the mod better.

## Tests

- `WolfStatus`: 40 health is 10 full hearts. 39 health is 9 full hearts and 1 heart with three quarters. 1 health is 1
  heart with one quarter. Absorption hearts follow the health hearts. Poison and wither change the kind.
- `WolfName.compose`: the name has the hearts before the hunger part, and no hearts if `show_health` is off.
- Sync: the text does not go out twice for the same health. It goes out at most once every 5 ticks.
- Client: the stats draw only for the wolf under the crosshair, only within 64 blocks, and not with the HUD hidden.
