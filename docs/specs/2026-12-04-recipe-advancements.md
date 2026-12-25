# Recipe advancements: unlock the wolf armor recipes

Status: draft. Scope: datagen (6 advancement files), tests. No Java logic, no client code.

## Goal

A player unlocks each wolf armor recipe in the recipe book when the player gets a matching item.

- Each recipe has 1 advancement.
- The advancement fires when the inventory holds the wolf armor of that recipe, an ingredient of that recipe, or when
  the recipe is unlocked in another way.
- The reward is the recipe.
- The advancement has no toast, no chat message and no tab entry.

## Rules

- Datagen writes the files. Do not edit `src/generated/resources`.
- The mod registers nothing in a game registry. A vanilla client must join. A vanilla client does not receive an
  advancement that has no `display`, so it sees only the recipe in its recipe book.
- One advancement for each recipe. No advancement unlocks the recipe of another tier.

## Now

`WolfJsonProvider.data` writes these recipes.

| Recipe id                                          | Type                        | Result                                                       |
|----------------------------------------------------|-----------------------------|--------------------------------------------------------------|
| `wolfarmor:leather_wolf_armor`                     | `crafting_shaped`           | leather wolf armor                                           |
| `wolfarmor:copper_wolf_armor`                      | `crafting_shaped`           | copper wolf armor                                            |
| `wolfarmor:iron_wolf_armor`                        | `crafting_shaped`           | iron wolf armor                                              |
| `wolfarmor:golden_wolf_armor`                      | `crafting_shaped`           | golden wolf armor                                            |
| `wolfarmor:diamond_wolf_armor`                     | `crafting_shaped`           | diamond wolf armor                                           |
| `minecraft:netherite_horse_armor_smithing`         | `smithing_transform`        | netherite wolf armor (the mod overrides this vanilla recipe) |

The chainmail tier and the netherite tier have no crafting recipe. A shaped recipe has the pattern ` H `, `XBX`, ` B `,
with a helmet `H`, boots `B` and an ingot `X` of the material.

The advancements of the mod are `armor_up` and `wolf_pack`. Both have a display and a toast. They do not unlock recipes.
No recipe has an advancement now, so no wolf armor recipe appears in the recipe book on its own.

## Design

### 1. Files

Datagen writes 6 files in `data/wolfarmor/advancement/recipes/equipment/`.

| File                                    | Reward                                        |
|-----------------------------------------|-----------------------------------------------|
| `leather_wolf_armor.json`               | `wolfarmor:leather_wolf_armor`                |
| `copper_wolf_armor.json`                | `wolfarmor:copper_wolf_armor`                 |
| `iron_wolf_armor.json`                  | `wolfarmor:iron_wolf_armor`                   |
| `golden_wolf_armor.json`                | `wolfarmor:golden_wolf_armor`                 |
| `diamond_wolf_armor.json`               | `wolfarmor:diamond_wolf_armor`                |
| `netherite_wolf_armor.json`             | `minecraft:netherite_horse_armor_smithing`    |

The path follows the vanilla rule `recipes/<category>/<recipe name>`. The loop in `WolfJsonProvider.data` that writes
the crafting recipes also writes the advancement. The smithing recipe gets its own call.

### 2. Contents of a crafting recipe advancement

Criteria:

- `has_wolf_armor`: trigger `minecraft:inventory_changed`. The item predicate matches the wolf armor stack of the tier.
- `has_helmet`: trigger `minecraft:inventory_changed`. The item is the helmet of the recipe (`t.craft().helmet()`).
- `has_boots`: trigger `minecraft:inventory_changed`. The item is the boots of the recipe (`t.craft().boots()`).
- `has_the_recipe`: trigger `minecraft:recipe_unlocked`, with the recipe id.

Requirements: 1 group with all 4 criteria. Any 1 criterion completes the advancement (logical OR).

Rewards: `{"recipes": ["wolfarmor:<tier>_wolf_armor"]}`.

There is no `display` and no `parent`. An advancement without a display does not show a toast, does not show in the
advancement screen, and does not go to the client.

Example for iron (the item predicate is the part to check in game):

```json
{
  "criteria": {
    "has_wolf_armor": {
      "trigger": "minecraft:inventory_changed",
      "conditions": { "items": [ {
        "items": "minecraft:iron_horse_armor",
        "predicates": { "minecraft:custom_data": { "tier": "iron" } }
      } ] }
    },
    "has_helmet": { "trigger": "minecraft:inventory_changed", "conditions": { "items": [ { "items": "minecraft:iron_helmet" } ] } },
    "has_boots":  { "trigger": "minecraft:inventory_changed", "conditions": { "items": [ { "items": "minecraft:iron_boots" } ] } },
    "has_the_recipe": { "trigger": "minecraft:recipe_unlocked", "conditions": { "recipe": "wolfarmor:iron_wolf_armor" } }
  },
  "requirements": [ [ "has_wolf_armor", "has_helmet", "has_boots", "has_the_recipe" ] ],
  "rewards": { "recipes": [ "wolfarmor:iron_wolf_armor" ] }
}
```

### 3. The wolf armor predicate

The wolf armor stack uses a vanilla horse armor item with the component `custom_data` (`tier`, `wolfarmor_item`). The
iron tier and the chainmail tier share the base item `minecraft:iron_horse_armor`. So the predicate must test the
component and not the item alone.

- The predicate tests `custom_data` with the key `tier` and the tier id. The partial match form (`predicates`) is used,
  so other keys do not matter.
- Vanilla horse armor has no `custom_data`. It does not match, so a plain horse armor does not unlock the recipe.
- The component `custom_data` is the same field that the mod already reads to find wolf armor.

### 4. The netherite smithing recipe

The recipe has no crafting ingredients. It takes diamond horse armor, a netherite upgrade template and a netherite
ingot. The advancement has these criteria.

- `has_wolf_armor`: the netherite wolf armor, as in section 3 with `tier` `netherite`.
- `has_diamond_wolf_armor`: the diamond wolf armor (`tier` `diamond`). This is the base of the recipe.
- `has_the_recipe`: `minecraft:recipe_unlocked` for `minecraft:netherite_horse_armor_smithing`.

Requirements and rewards are as in section 2, with the vanilla recipe id in `rewards`. The recipe belongs to the
`minecraft` namespace, so the file stays in the `wolfarmor` namespace and only the reward names the other namespace.

### 5. Datagen

- A method `WolfTiers.recipeAdvancement(Tier)` builds the JSON from the tier table, so no file text is written by
  hand.
- A method `WolfTiers.smithingAdvancement()` builds the netherite file.
- A helper `WolfTiers.hasWolfArmor(Tier)` returns the `inventory_changed` criterion of section 3. The 2 builders and
  the test use it.
- `WolfJsonProvider.data` calls the builders. No other file changes.

## Approaches

| Approach   | Description                                                                                                      | Trade-off                                                                                                  |
|------------|------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------|
| A (picked) | 1 advancement for each recipe. Triggers: the wolf armor, the helmet or boots, and the recipe itself. No display. | Matches the vanilla recipe advancements. 6 small files.                                                    |
| B          | 1 advancement that unlocks all recipes when the player has any wolf armor.                                       | 1 file. A player who holds 1 tier sees all tiers, including diamond. Refused.                              |
| C          | Reuse `armor_up` or `wolf_pack` with a reward.                                                                   | Those advancements have a toast and fire when a wolf is equipped. They are too late for a recipe. Refused. |
| D          | Set `doLimitedCrafting` off, so all recipes show at once.                                                        | No file. It changes a game rule of the whole world. Refused.                                               |

## Interactions

- Items that change the inventory fire `inventory_changed`: pickup, crafting, a chest, `/give` and the loot of a dungeon
  chest. A player who already holds the item when the advancement is installed gets it on the next inventory change,
  as for vanilla recipes.
- The chainmail tier and the netherite tier have no crafting recipe. A chainmail armor from `/give` unlocks nothing,
  because there is nothing to unlock. A netherite armor unlocks the smithing recipe.
- Vanilla may have its own advancement for the netherite horse armor smithing recipe. The 2 advancements give the same
  recipe. A double reward does no harm.
- A data pack that removes a recipe leaves the advancement. The reward names a recipe that does not exist. The game logs
  a warning and no error.
- The recipe book on a vanilla client shows the result with the item name and the model of the stack. The recipe
  display carries the components.
- The multi-loader work does not change this. The files are data and are the same on both loaders.

## Risks

- The `predicates` field of the item predicate is the form for the 26.x data components. The builder must check the
  exact JSON of 26.3 against the game, and must check that the `custom_data` predicate matches a partial value. If it
  needs an exact value, put the full `custom_data` value in the predicate.
- The `recipe_unlocked` criterion with a recipe of another namespace (`minecraft:`) must load without a warning.
- The check that a vanilla client does not get the advancement is by the rule of the game, not by a test of the packets
  of this mod. The in game test covers it.

## Tests

- JUnit: `WolfTiers.recipeAdvancement` for each tier that has a recipe. The file has 4 criteria, 1 requirement group of
  4, a reward with the id of the recipe and no `display` key.
- JUnit: `smithingAdvancement` has the 3 criteria, the vanilla recipe id in the reward and no `display` key.
- JUnit: the predicate of the iron tier has `tier` `iron` and the predicate of the chainmail tier has `tier`
  `chainmail`, with the same item.
- JUnit: the provider writes exactly 6 advancement files in the new folder.
- Datagen: `runDatagen` writes the 6 files. A second run changes nothing.
- Game test: a player gets an iron wolf armor with `/give`. The recipe `wolfarmor:iron_wolf_armor` is in the recipe
  book. The other tiers stay locked.
- Game test: a player gets an iron helmet. The iron recipe unlocks. A player who gets a vanilla iron horse armor
  (no `custom_data`) unlocks nothing.
- Game test: a player who gets a diamond wolf armor unlocks the diamond recipe and the smithing recipe.
- Game test: `/recipe give` of a recipe completes its advancement.
- Client game test: a toast does not show and the advancement screen has no new entry. A screenshot is taken.

## Open questions

- Is the ingot a component? Proposal: no. An iron ingot is too common. It would unlock the iron recipe in the first
  minutes of a world. The helmet and the boots are the unique items of the recipe. The user may want the ingot too.
- Does "the recipe" in the request mean the `recipe_unlocked` criterion (this spec) or something else? This spec reads
  it as the vanilla `has_the_recipe` criterion.
- Should the diamond wolf armor unlock the smithing recipe only when the player also has the template? Proposal: no. A
  player who holds the diamond armor sees the recipe in the book. The recipe shows what is missing.
- Should the chainmail tier get a recipe or a recipe advancement later? It has none by design.
