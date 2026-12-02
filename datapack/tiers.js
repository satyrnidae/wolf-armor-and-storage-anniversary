// Tier table for the seven wolf armors. Every tier but chainmail and netherite is a crafting table recipe, and copper, iron, gold and diamond are also hammer smithing upgrades. Defense/toughness/knockback mirror WolfArmorItem.java:
// sum of the four player slots for defense, x4 for toughness and knockback resistance.
// base = vanilla item the stack rides on. Leather rides leather horse armor, the dyeable one. Nothing else is in #dyeable,
// so nothing else can be dyed.
// Upgrade path. A smithing base only matches item ids, so each tier lists the ids it upgrades from. Armadillo wolf armor and
// leather horse armor are the entry level, copper goes on to iron or gold, and iron and chainmail go on to diamond.
// Chainmail is unobtainable and rides iron horse armor, so it follows the iron route. Gold is a dead end, it has less durability than what
// it would upgrade into, so it is never a base.
const WOLF = "minecraft:wolf_armor";
const LEATHER = "minecraft:leather_horse_armor";
const COPPER = "minecraft:copper_horse_armor";
const IRON = "minecraft:iron_horse_armor";

const tiers = [
  { id: "leather", name: "Leather Wolf Armor", base: "minecraft:leather_horse_armor", defense: 7, toughness: 0, knockback: 0, durability: 65, repair: "minecraft:leather", equipSound: "minecraft:item.armor.equip_leather", dyeable: true,
    craft: { x: "minecraft:leather", helmet: "minecraft:leather_helmet", boots: "minecraft:leather_boots" } },
  { id: "copper", name: "Copper Wolf Armor", base: "minecraft:copper_horse_armor", defense: 10, toughness: 0, knockback: 0, durability: 143, repair: "minecraft:copper_ingot", equipSound: "minecraft:item.armor.equip_copper",
    craft: { x: "minecraft:copper_ingot", helmet: "minecraft:copper_helmet", boots: "minecraft:copper_boots" },
    smith: "minecraft:copper_ingot", from: [WOLF, LEATHER] },
  // Unobtainable on purpose, other animal armor has no chainmail. No recipe, upgrade or dungeon loot, but the tier stays for
  // give and the loot table. It rides iron horse armor, so it still works as a base for the diamond upgrade.
  { id: "chainmail", name: "Chainmail Wolf Armor", base: "minecraft:iron_horse_armor", defense: 12, toughness: 0, knockback: 0, durability: 195, repair: "minecraft:iron_ingot", equipSound: "minecraft:item.armor.equip_chain" },
  { id: "iron", name: "Iron Wolf Armor", base: "minecraft:iron_horse_armor", defense: 15, toughness: 0, knockback: 0, durability: 195, repair: "minecraft:iron_ingot", equipSound: "minecraft:item.armor.equip_iron",
    craft: { x: "minecraft:iron_ingot", helmet: "minecraft:iron_helmet", boots: "minecraft:iron_boots" }, smith: "minecraft:iron_ingot", from: [COPPER] },
  { id: "golden", name: "Golden Wolf Armor", base: "minecraft:golden_horse_armor", defense: 11, toughness: 0, knockback: 0, durability: 91, repair: "minecraft:gold_ingot", equipSound: "minecraft:item.armor.equip_gold",
    craft: { x: "minecraft:gold_ingot", helmet: "minecraft:golden_helmet", boots: "minecraft:golden_boots" }, smith: "minecraft:gold_ingot", from: [COPPER] },
  { id: "diamond", name: "Diamond Wolf Armor", base: "minecraft:diamond_horse_armor", defense: 20, toughness: 8, knockback: 0, durability: 429, repair: "minecraft:diamond", equipSound: "minecraft:item.armor.equip_diamond",
    craft: { x: "minecraft:diamond", helmet: "minecraft:diamond_helmet", boots: "minecraft:diamond_boots" }, smith: "minecraft:diamond", from: [IRON] },
  // No crafting recipe, give and loot only like the mod. The one in-game route is vanilla's netherite horse armor smithing
  // recipe, overridden and fixed up in the netherite upgrade region below. It rides netherite horse armor so that recipe,
  // which takes diamond horse armor, can't take a finished one back.
  { id: "netherite", name: "Netherite Wolf Armor", base: "minecraft:netherite_horse_armor", defense: 20, toughness: 12, knockback: 0.4, durability: 481, repair: "minecraft:netherite_ingot", equipSound: "minecraft:item.armor.equip_netherite", fireproof: true },
];

const slotMod = (t, type, amount, op = "add_value") => ({
  type, id: `wolfarmor:${t.id}_${type.split(":")[1]}`, amount, operation: op, slot: "body",
});

// Item stack components shared by give commands, recipe results and loot entries
function components(t) {
  const c = {
    "minecraft:item_model": `wolfarmor:${t.id}_wolf_armor`,
    "minecraft:item_name": { text: t.name },
    "minecraft:custom_data": { wolfarmor_item: 1, tier: t.id, wolfarmor: { is_wolf_armor: true } },
    "minecraft:max_stack_size": 1,
    "minecraft:max_damage": t.durability,
    // an item only counts as damageable with both of these. Horse armor bases carry neither by default
    "minecraft:damage": 0,
    "minecraft:repairable": { items: t.repair },
    "minecraft:equippable": {
      slot: "body",
      allowed_entities: "minecraft:wolf",
      asset_id: `wolfarmor:${t.id}`,
      equip_sound: t.equipSound,
      dispensable: true,
      // no equip_on_interact: that path skips vanilla's checks, so a player could armor a pup or a wolf nobody owns. Without it
      // the wolf's own interact code equips it, which wants a tamed, adult wolf owned by the player. A dispenser still bypasses it.
      swappable: false,
      damage_on_hurt: true,
      can_be_sheared: true,
      shearing_sound: "minecraft:item.armor.unequip_wolf",
    },
    "minecraft:attribute_modifiers": [
      slotMod(t, "minecraft:armor", t.defense),
      ...(t.toughness ? [slotMod(t, "minecraft:armor_toughness", t.toughness)] : []),
      ...(t.knockback ? [slotMod(t, "minecraft:knockback_resistance", t.knockback)] : []),
    ],
  };
  if (t.fireproof) c["minecraft:damage_resistant"] = { types: "#minecraft:is_fire" };
  if (t.dyeable) c["minecraft:dyed_color"] = 10511680; // vanilla leather brown
  return c;
}

const stack = (t) => ({ id: t.base, count: 1, components: components(t) });

// Command-syntax stack: JSON keys are valid SNBT, so this passes straight through
const give = (t) => `${t.base}[${Object.entries(components(t)).map(([k, v]) => `${k}=${JSON.stringify(v)}`).join(",")}]`;

const recipe = (t) => ({
  type: "minecraft:crafting_shaped",
  category: "equipment",
  pattern: [" H ", "XBX", " B "],
  key: { H: t.craft.helmet, B: t.craft.boots, X: t.craft.x },
  result: stack(t),
});

//region Smithing hammer
// The smithing template for the tier upgrades, and it wears out. The wear-out design is in smithing-durability-poc/README.md.
// mcb reads a quote character anywhere in a command line as the start of a string, so an apostrophe in a name has to go
// through as a unicode escape. Valid in both JSON and SNBT. No current name needs it.
const esc = (text) => text.split("'").join(String.fromCharCode(92) + "u0027");

// A recipe can't require components on a template, so its base is an item survival can't obtain, and nothing without
// these components can exist unless it was spawned by command. durability = upgrades per hammer.
const hammer = { id: "smithing_hammer", base: "minecraft:knowledge_book", name: "Smithing Hammer", durability: 16 };

const hammerComponents = (damage = 0) => ({
  "minecraft:item_model": `wolfarmor:${hammer.id}`,
  "minecraft:item_name": { text: hammer.name },
  "minecraft:custom_data": { wolfarmor_item: 1, kind: "hammer" },
  "minecraft:max_stack_size": 1,
  "minecraft:max_damage": hammer.durability,
  "minecraft:damage": damage,
  "minecraft:lore": [
    { text: "Upgrade Template", color: "gray", italic: false },
    { text: "Applies to: Wolf Armor", color: "blue", italic: false },
  ],
});

const hammerStack = () => ({ id: hammer.base, count: 1, components: hammerComponents() });
const giveHammer = (damage = 0) => esc(`${hammer.base}[${Object.entries(hammerComponents(damage)).map(([k, v]) => `${k}=${JSON.stringify(v)}`).join(",")}]`);

// Copper over a stick
const hammerRecipe = () => ({
  type: "minecraft:crafting_shaped",
  category: "equipment",
  pattern: ["I", "S"],
  key: { I: "minecraft:copper_ingot", S: "minecraft:stick" },
  result: hammerStack(),
});

const smithTiers = () => tiers.filter((t) => t.smith);

// Smithing always consumes the template and nothing in a recipe can change that. recipe_crafted fires on the take with the
// ingredients still in the slots, so one advancement per damage level matches the hammer's exact damage and its reward
// function hands back a copy at damage + 1. At max damage nothing comes back, which is the hammer breaking.
// The custom_data predicate has to be an SNBT string, the JSON object form never matches.
const hammerUse = (d) => ({
  criteria: {
    crafted: {
      trigger: "minecraft:recipe_crafted",
      conditions: {
        recipes: smithTiers().map((t) => `wolfarmor:${t.id}_upgrade`),
        ingredients: [{
          items: hammer.base,
          predicates: { "minecraft:custom_data": '{kind:"hammer"}', "minecraft:damage": { damage: d } },
        }],
      },
    },
  },
  rewards: { function: `wolfarmor:hammer/d${d}` },
});

const hammerUseLines = (d) => [
  `advancement revoke @s only wolfarmor:hammer/d${d}`,
  d + 1 >= hammer.durability ? "playsound minecraft:entity.item.break player @s" : `give @s ${giveHammer(d + 1)}`,
];

// The result is the target's base item with the base's components copied over and a custom_data that says which tier to
// build. The model is left alone, clearing item_model gives a missing model block. The marker replaces custom_data, which
// is fine because the fix-up below rewrites it. A function swaps in the real components. The base is any armor that can
// ride wolf armor, so a vanilla horse armor is accepted along with ours, and a recipe can't tell them apart.
const upgradeMarker = (t) => `{wolfarmor:{upgrade_to:"${t.id}"}}`;

const smithing = (t) => ({
  type: "minecraft:smithing_transform",
  template: hammer.base,
  base: t.from,
  addition: t.smith,
  result: { id: t.base, components: { "minecraft:custom_data": { wolfarmor: { upgrade_to: t.id } } } },
});

// Everything but damage, so wear carries over. "!" drops dyed_color so a dyed base doesn't tint a metal tier.
const tierModifier = (t) => {
  const { "minecraft:damage": _wear, ...comps } = components(t);
  return { type: "minecraft:set_components", components: { ...comps, ...(t.dyeable ? {} : { "!minecraft:dyed_color": {} }) } };
};

// inventory_changed has no slot, so the function scans every slot
const scanLines = (match, modifier) => {
  const slots = [...Array.from({ length: 36 }, (_, i) => `container.${i}`), "weapon.offhand"];
  return slots.map((slot) => `execute if items entity @s ${slot} ${match} run item modify entity @s ${slot} ${modifier}`);
};

const tierUpgradeAdvancement = (t) => ({
  criteria: {
    changed: {
      trigger: "minecraft:inventory_changed",
      conditions: { items: [{ items: t.base, predicates: { "minecraft:custom_data": upgradeMarker(t) } }] },
    },
  },
  rewards: { function: `wolfarmor:upgrade/${t.id}` },
});

const tierUpgradeLines = (t) => [
  `advancement revoke @s only wolfarmor:upgrade/${t.id}`,
  ...scanLines(`${t.base}[minecraft:custom_data~${upgradeMarker(t)}]`, `wolfarmor:upgrade/${t.id}`),
];
//endregion

//region Netherite upgrade
// Ingredients only match item ids, so vanilla's netherite horse armor recipe accepts our diamond wolf armor, and the result
// copies the base's components. We keep that and leave the override's result alone, so it comes out as a netherite horse
// armor that still looks like and carries the diamond tier. Clearing item_model gives a missing model block, so the marker
// is the tier instead: netherite wolf armor rides netherite horse armor, so one marked is_wolf_armor with tier diamond is
// an upgrade that hasn't been rebuilt. Real diamond horse armor has no marker and upgrades as vanilla.
// damage is left out of the modifier, so the wear carries over.
const netheriteSmithing = () => ({
  type: "minecraft:smithing_transform",
  template: "minecraft:netherite_upgrade_smithing_template",
  base: "minecraft:diamond_horse_armor",
  addition: "#minecraft:netherite_tool_materials",
  result: { id: "minecraft:netherite_horse_armor" },
});

const netherite = () => tiers.find((t) => t.id === "netherite");

const upgradeModifier = () => tierModifier(netherite());

// inventory_changed has no slot, so the function scans. The advancement only narrows it to a marked, still diamond tier stack
const upgradeAdvancement = () => ({
  criteria: {
    changed: {
      trigger: "minecraft:inventory_changed",
      conditions: {
        items: [{
          items: "minecraft:netherite_horse_armor",
          predicates: { "minecraft:custom_data": '{wolfarmor:{is_wolf_armor:1b},tier:"diamond"}' },
        }],
      },
    },
  },
  rewards: { function: "wolfarmor:upgrade/netherite" },
});

const upgradeLines = () => [
  "advancement revoke @s only wolfarmor:upgrade/netherite",
  ...scanLines('minecraft:netherite_horse_armor[minecraft:custom_data~{wolfarmor:{is_wolf_armor:1b},tier:"diamond"}]', "wolfarmor:upgrade/netherite"),
];
//endregion

// For other datapacks: {"type":"minecraft:loot_table","value":"wolfarmor:item/iron_wolf_armor"}
const lootTable = (id, base, comps) => ({
  pools: [{ rolls: 1, entries: [{ type: "minecraft:item", name: base, modifier: { type: "minecraft:set_components", components: comps } }] }],
});

module.exports = { esc, tiers, stack, give, recipe, hammer, hammerStack, giveHammer, hammerRecipe, hammerUse, hammerUseLines, smithTiers, smithing, tierModifier, tierUpgradeAdvancement, tierUpgradeLines, lootTable, components, hammerComponents, netheriteSmithing, upgradeModifier, upgradeAdvancement, upgradeLines };
