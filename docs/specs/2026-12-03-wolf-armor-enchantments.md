# Wolf armor enchantments: armor enchantments on wolf armor

Status: draft. Scope: datagen (components, enchantment tag), server code (2 mixins and 1 plain class), tests.

## Goal

A wolf armor item accepts the armor enchantments of vanilla, and the effects work on the wolf that wears it.
Examples are Protection, Blast Protection, Feather Falling, Thorns, Respiration (water breathing) and Depth Strider.
The enchantments also work through the enchanting table, the anvil and enchanted books.

Weapon enchantments are out of scope. The legacy mod let wolf armor take Sharpness and Knockback. The mod now equips
a wolf with a weapon item in its main hand, and that item carries its own enchantments.

## Rules

- The mod registers nothing in a game registry. A vanilla client must join.
- Vanilla horse armor must stay un-enchantable. A wolf armor stack rides a horse armor base item, so an item tag cannot
  separate the two. The mixin tests the stack, not the item.
- Mixins stay thin. The decisions live in a plain class `WolfEnchantments` that JUnit can test.
- Datagen writes the enchantment tag and the `enchantable` component. Do not edit `src/generated/resources`.

## Legacy behavior

Source: `D:\satyrnidae\minecraft\mods\wolf-armor-and-storage-1.12.2` and `wolf-armor-and-storage` (Fabric 4.x).

- Accepted types: breakable, weapon, armor, armor feet. The Fabric 4.x port adds armor chest. Sweeping is refused.
- Enchantability comes from the tier material.
- Effects came from the wolf itself. The wolf read `EnchantmentHelper` calls on its armor stack. Mending repaired the
  armor from XP orbs that touched the wolf.
- A mixin on `Enchantment.isAcceptableItem` redirects the test to the item (`CustomEnchantableItem`). This is the same
  idea as the mixin of this spec. The item class is not available now, because the mod has no item class.
- The 1.19.2 legacy mod has no enchantment support. A TODO in `WolfArmorItem` names the idea.

## Facts of Minecraft 26.3

Checked with `javap` on the merged jar.

- Enchantments are data. `Enchantment.definition()` holds `supportedItems` (a `HolderSet<Item>`), `primaryItems` and
  `slots` (`EquipmentSlotGroup[]`).
- `Enchantment.isSupportedItem(ItemStack)` and `canEnchant(ItemStack)` test the item type only. `isPrimaryItem` calls
  `isSupportedItem` first. The enchanting table uses `isPrimaryItem`. The anvil uses `canEnchant`.
- A stack takes an enchantment in the table only with the `minecraft:enchantable` component. Horse armor has none.
- `EnchantmentHelper.runIterationOnEquipment` visits every slot, `BODY` included. It runs an effect only if
  `Enchantment.matchingSlot(slot)` is true. The vanilla armor enchantments use the slot group `armor`, which is
  head, chest, legs and feet. The slot `body` is not in that group. So an enchanted wolf armor has no effect now.
- Attribute effects (Respiration, Depth Strider, Soul Speed) run through `forEachModifier(stack, slot, consumer)`.
  Location effects (Frost Walker) run through `runLocationChangedEffects`. Both end in `matchingSlot`.
- `matchingSlot` is called at 3 sites of `EnchantmentHelper`. The sites are `runIterationOnItem(stack, slot, entity,
  visitor)`, `lambda$forEachModifier$3` and 1 more. The builder must find the third site.
- Unbreaking and Mending use the slot group `any`. They already work for any enchanted stack that takes damage.

## Which enchantments

An enchantment tag `wolfarmor:wolf_armor` lists the accepted enchantments. Datagen writes it. A data pack may add
modded enchantments to the tag.

| Enchantment                   | Effect on a wolf                                                       | In the tag |
|-------------------------------|------------------------------------------------------------------------|------------|
| Protection                    | Reduces damage.                                                        | yes        |
| Fire Protection               | Reduces fire damage and burn time.                                     | yes        |
| Blast Protection              | Reduces explosion damage and knockback.                                | yes        |
| Projectile Protection         | Reduces arrow damage.                                                  | yes        |
| Feather Falling               | Reduces fall damage.                                                   | yes        |
| Thorns                        | Damages an attacker.                                                   | yes        |
| Respiration                   | `oxygen_bonus`. The wolf holds its breath longer.                      | yes        |
| Depth Strider                 | `water_movement_efficiency`. The wolf swims faster.                    | yes        |
| Frost Walker                  | Freezes water under the wolf.                                          | yes        |
| Soul Speed                    | `movement_efficiency`. The wolf runs faster on soul blocks.            | yes        |
| Unbreaking                    | Reduces armor wear.                                                    | yes        |
| Mending                       | Repair from XP orbs. See the open questions.                           | yes        |
| Curse of Vanishing            | The armor does not drop at death.                                      | yes        |
| Aqua Affinity                 | Needs `submerged_mining_speed`. A wolf has no such attribute.          | no         |
| Swift Sneak                   | `sneaking_speed`. See `2026-12-04-wolf-stance.md`. Added by that spec. | no         |
| Curse of Binding              | `prevent_armor_change`. The player cannot remove the armor.            | yes        |
| Weapon and tool enchantments  | Out of scope.                                                          | no         |

The attribute list comes from `LivingEntity.createLivingAttributes`. A wolf has `oxygen_bonus`,
`water_movement_efficiency` and `movement_efficiency`. It has no `submerged_mining_speed` or `sneaking_speed`.

## Design

### Component

Datagen adds `minecraft:enchantable` to each tier stack in `WolfTiers.components`.

| Tier      | Value | Reason                                       |
|-----------|-------|----------------------------------------------|
| leather   | 15    | Vanilla leather armor value.                 |
| copper    | 8     | Vanilla copper armor value.                  |
| chainmail | 12    | Vanilla chainmail armor value.               |
| iron      | 9     | Vanilla iron armor value.                    |
| golden    | 25    | Vanilla golden armor value.                  |
| diamond   | 10    | Vanilla diamond armor value.                 |
| netherite | 15    | Vanilla netherite armor value.               |

The values match the legacy material table. The builder must check them against the vanilla armor materials of 26.3.

### Mixin 1: `EnchantmentMixin`

Target: `Enchantment`. Inject at `HEAD` of `isSupportedItem(ItemStack)` and `canEnchant(ItemStack)`, both cancellable.

- If the stack is not a wolf armor stack, do nothing. Vanilla logic runs, and horse armor stays refused.
- If the stack is a wolf armor stack, return `WolfEnchantments.accepts(enchantment, stack)`.

Wolf armor detection reuses the existing check of the `wolfarmor_item` custom data.

`WolfEnchantments.accepts` tests membership of the enchantment in the tag `wolfarmor:wolf_armor`. A mixin on
`Enchantment` has no holder, so the plain class keeps a `Set<Enchantment>`. The set is rebuilt when tags load. Use the
Fabric `CommonLifecycleEvents.TAGS_LOADED` event, with the registry access of the server. An empty set refuses all.

### Mixin 2: `EnchantmentHelperMixin`

Target: `EnchantmentHelper`. Redirect the call `Enchantment.matchingSlot(slot)` at the sites listed above to
`WolfEnchantments.matchingSlot(enchantment, slot, stack)`.

- The helper returns the vanilla result if it is true.
- If `slot` is `BODY` and the stack is a wolf armor stack, the helper returns true if any group of the enchantment
  `slots` is `armor`, `head`, `chest`, `legs`, `feet` or `body`.
- Else it returns false.

The redirect at `lambda$forEachModifier$3` has no stack in scope. Inject into `forEachModifier(ItemStack, EquipmentSlot,
BiConsumer)` instead, or redirect the lambda with a captured argument. The builder picks the form that compiles.

### Datagen

- `WolfJsonProvider` writes `data/wolfarmor/tags/enchantment/wolf_armor.json`.
- `WolfTiers.components` writes the `enchantable` component.
- The lang file needs no change. The enchantment names are vanilla.

## Approaches

| Approach   | Description                                                                                              | Trade-off                                                                              |
|------------|----------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------|
| A (picked) | Mixins on `Enchantment` and `EnchantmentHelper`, with the tag as the allow list.                         | 2 thin mixins. Data pack control. Needs the `matchingSlot` call sites.                 |
| B          | Add the horse armor items to the vanilla enchantable tags.                                               | No mixin, but horse armor becomes enchantable too. The slot problem stays. Refused.    |
| C          | Copy the effects to the wolf in Java (legacy style): read the level, change damage in a mixin on `Wolf`. | No slot mixin, but 1 handler per effect, and modded enchantments do not work. Refused. |
| D          | Move the armor to a slot of the group `armor`.                                                           | Breaks the slot, the render and the menu. Refused.                                     |

The user chose a mixin because of the horse armor rule. This spec uses approach A.

## Interactions

- Netherite smithing: `NetheriteUpgrade` must keep the enchantments of the input stack. Check the smithing result.
- Vanishing: `WolfStorage.dropAll` must keep a wolf armor stack that has Curse of Vanishing out of the drop. Check
  the vanilla `prevent_equipment_drop` effect against `dropAll`, which drops the body slot itself.
- Curse of Binding: a player that is not in creative mode must not remove the armor by any path. The test is
  `EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)`. The builder must check the name.
  The paths are:
  - The body armor slot of `WolfMenu` (slot 48): `mayPickup` returns false. Shift click from this slot also fails,
    because it calls `mayPickup`. Swapping with the cursor stack fails for the same reason.
  - The shears: `Wolf.canShearEquipment(Player)` returns false for a cursed stack. The mixin on `Wolf` stays thin and
    calls `WolfEnchantments.canRemove(stack, player)`.
  - The `WolfActions` code that takes the armor off (if it exists): call the same method.
  - The plain menu for a client without the mod has no armor slot, so it needs no change.
  - A dispenser or a command may still change the armor. This matches vanilla.
  - The slot gives no message. A silent refusal is the vanilla behavior of the player armor slot.
- Armor wear: the wolf armor stack takes damage with `damage_on_hurt`. Unbreaking then applies by the slot group `any`.
- The wolf screen shows the armor value. Protection has no effect on that number, as for a player.
- Tooltips: the enchantment lines come from the `enchantments` component, so a vanilla client shows them.

## Tests

- JUnit: `WolfEnchantments.accepts` for each row of the tag, for a stack that is not wolf armor, and for an empty set.
- JUnit: `WolfEnchantments.matchingSlot` for `BODY` with each slot group, and for a non-wolf-armor stack.
- Client jar harness or game test: a wolf with Protection IV armor takes less damage than one with plain armor.
- Same, for Respiration (drowning time), Thorns (attacker damage), Feather Falling and Depth Strider.
- JUnit: `WolfEnchantments.canRemove` for a plain stack, a cursed stack, and a cursed stack with a creative player.
- Game test: a cursed wolf armor stays in slot 48 after a click, a shift click and shears. A plain one comes off.
- Anvil: a book of Protection joins wolf armor. The same book on vanilla horse armor is refused.
- Enchanting table: wolf armor gets an enchantment. Vanilla horse armor shows no option.
- Datagen: the tag file and the `enchantable` component exist.

## Open questions

- Mending: the legacy 1.12.2 mod repaired wolf armor from XP orbs that touched the wolf. Vanilla repairs only the
  stacks of a player. Port the legacy behavior, or accept that Mending works only through the anvil? Proposal: port
  it as a later phase, behind its own option.
- Thorns: vanilla applies Thorns damage to the attacker of the wearer. Check that `Wolf.hurtServer` reaches
  `doPostAttackEffects` with the wolf as the victim.
- Soul Speed and Frost Walker: confirm that a wolf runs the location based effect each tick.
- Curse of Binding in creative mode: vanilla lets a creative player remove cursed armor. Proposal: the same rule here.
- Curse of Binding and a dead wolf: the armor drops with the other items. Proposal: keep this, as vanilla does.
