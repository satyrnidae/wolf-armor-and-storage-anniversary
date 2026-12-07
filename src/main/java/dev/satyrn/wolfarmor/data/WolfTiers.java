// The tier table of the seven wolf armors, and the JSON of their item stacks. This replaces tiers.js. The data
// generators and the runtime code read the same table, so the code defines a stack once. Defense, toughness and
// knockback mirror WolfArmorItem.java. Defense is the sum of the four player slots. Toughness and knockback resistance
// are 4 times that sum. A tier uses a vanilla base item. Leather uses leather horse armor, the dyeable one. Nothing
// else is in #dyeable, so the player cannot dye anything else. Chainmail has no recipe, it comes only from the
// armorer, and it uses iron horse armor.
package dev.satyrn.wolfarmor.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import org.jspecify.annotations.NonNull;

public final class WolfTiers {
	/** Crafting ingredients of a tier: the ingredient item, the helmet and the boots. */
	public record Craft(String ingredient, String helmet, String boots) {
	}

	public record Tier(String id, String name, String base, int defense, int toughness, double knockback, int durability,
		int enchantability, String repair, String equipSound, boolean dyeable, boolean fireproof, Craft craft) {
		public String item() {
			return this.id + "_wolf_armor";
		}
	}

	/** Brown of dyeable leather, as the signed ARGB int of 0xA06540. */
	public static final int LEATHER_BROWN = -6265536;
	/** The color of undyed leather armor in the dyed_color component. */
	private static final int LEATHER_DYE = 10511680;

	public static final List<@NonNull Tier> TIERS = List.of(
		new Tier("leather", "Leather Wolf Armor", "minecraft:leather_horse_armor", 7, 0, 0, 65, 15, "minecraft:leather",
			"minecraft:item.armor.equip_leather", true, false,
			new Craft("minecraft:leather", "minecraft:leather_helmet", "minecraft:leather_boots")),
		new Tier("copper", "Copper Wolf Armor", "minecraft:copper_horse_armor", 10, 0, 0, 143, 8, "minecraft:copper_ingot",
			"minecraft:item.armor.equip_copper", false, false,
			new Craft("minecraft:copper_ingot", "minecraft:copper_helmet", "minecraft:copper_boots")),
		// Other animal armor has no chainmail, so the tier has no recipe. The armorer sells it, and it stays
		// available for give and the loot table.
		new Tier("chainmail", "Chainmail Wolf Armor", "minecraft:iron_horse_armor", 12, 0, 0, 195, 12, "minecraft:iron_ingot",
			"minecraft:item.armor.equip_chain", false, false, null),
		new Tier("iron", "Iron Wolf Armor", "minecraft:iron_horse_armor", 15, 0, 0, 195, 9, "minecraft:iron_ingot",
			"minecraft:item.armor.equip_iron", false, false,
			new Craft("minecraft:iron_ingot", "minecraft:iron_helmet", "minecraft:iron_boots")),
		new Tier("golden", "Golden Wolf Armor", "minecraft:golden_horse_armor", 11, 0, 0, 91, 25, "minecraft:gold_ingot",
			"minecraft:item.armor.equip_gold", false, false,
			new Craft("minecraft:gold_ingot", "minecraft:golden_helmet", "minecraft:golden_boots")),
		new Tier("diamond", "Diamond Wolf Armor", "minecraft:diamond_horse_armor", 20, 8, 0, 429, 10, "minecraft:diamond",
			"minecraft:item.armor.equip_diamond", false, false,
			new Craft("minecraft:diamond", "minecraft:diamond_helmet", "minecraft:diamond_boots")),
		// No crafting recipe, give and loot only. The one route in the game is the vanilla netherite horse armor smithing
		// recipe, see NetheriteUpgrade. It uses netherite horse armor, so that recipe, which takes diamond horse armor,
		// cannot take a finished one back.
		new Tier("netherite", "Netherite Wolf Armor", "minecraft:netherite_horse_armor", 20, 12, 0.4, 481, 15,
			"minecraft:netherite_ingot", "minecraft:item.armor.equip_netherite", false, true, null));

	private WolfTiers() {
	}

	public static Tier tier(String id) {
		return TIERS.stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow();
	}

	/** JSON object from pairs of a key and a value. A value is a JsonElement, a String, a Number or a Boolean. */
	public static JsonObject obj(Object... pairs) {
		JsonObject json = new JsonObject();
		for (int i = 0; i < pairs.length; i += 2) {
			json.add((String) pairs[i], element(pairs[i + 1]));
		}
		return json;
	}

	public static JsonArray array(Object... values) {
		JsonArray json = new JsonArray();
		for (Object value : values) {
			json.add(element(value));
		}
		return json;
	}

	private static JsonElement element(Object value) {
		return switch (value) {
			case JsonElement json -> json;
			case String text -> new com.google.gson.JsonPrimitive(text);
			case Number number -> new com.google.gson.JsonPrimitive(number);
			case Boolean bool -> new com.google.gson.JsonPrimitive(bool);
			default -> throw new IllegalArgumentException(String.valueOf(value));
		};
	}

	private static JsonObject modifier(Tier tier, String type, Number amount) {
		return obj("type", type, "id", "wolfarmor:" + tier.id() + "_" + type.split(":")[1], "amount", amount,
			"operation", "add_value", "slot", "body");
	}

	/** The components of a tier stack. The order is the order of the give command. */
	public static JsonObject components(Tier t) {
		JsonObject c = new JsonObject();
		c.addProperty("minecraft:item_model", "wolfarmor:" + t.id() + "_wolf_armor");
		c.add("minecraft:item_name", obj("text", t.name()));
		c.add("minecraft:custom_data", obj("wolfarmor_item", 1, "tier", t.id(), "wolfarmor", obj("is_wolf_armor", true)));
		c.addProperty("minecraft:max_stack_size", 1);
		c.addProperty("minecraft:max_damage", t.durability());
		// An item only counts as damageable with both of these. Horse armor bases carry neither by default.
		c.addProperty("minecraft:damage", 0);
		c.add("minecraft:repairable", obj("items", t.repair()));
		c.add("minecraft:enchantable", obj("value", t.enchantability()));
		// The stack has no equip_on_interact. That path skips vanilla checks, so a player could armor a pup or a wolf that
		// nobody owns. Without it, the interact code of the wolf equips the armor. That code wants a tamed adult wolf of the
		// player.
		c.add("minecraft:equippable", obj("slot", "body", "allowed_entities", "minecraft:wolf", "asset_id",
			"wolfarmor:" + t.id(), "equip_sound", t.equipSound(), "dispensable", true, "swappable", false,
			"damage_on_hurt", true, "can_be_sheared", true, "shearing_sound", "minecraft:item.armor.unequip_wolf"));
		JsonArray modifiers = new JsonArray();
		modifiers.add(modifier(t, "minecraft:armor", t.defense()));
		if (t.toughness() != 0) {
			modifiers.add(modifier(t, "minecraft:armor_toughness", t.toughness()));
		}
		if (t.knockback() != 0) {
			modifiers.add(modifier(t, "minecraft:knockback_resistance", t.knockback()));
		}
		c.add("minecraft:attribute_modifiers", modifiers);
		if (t.fireproof()) {
			c.add("minecraft:damage_resistant", obj("types", "#minecraft:is_fire"));
		}
		if (t.dyeable()) {
			c.addProperty("minecraft:dyed_color", LEATHER_DYE);
		}
		return c;
	}

	public static JsonObject stack(Tier t) {
		return obj("id", t.base(), "count", 1, "components", components(t));
	}

	public static JsonObject recipe(Tier t) {
		if (t.craft() == null) {
			throw new IllegalArgumentException("The tier " + t.id() + " has no crafting recipe");
		}
		return obj("type", "minecraft:crafting_shaped", "category", "equipment",
			"pattern", array(" H ", "XBX", " B "),
			"key", obj("H", t.craft().helmet(), "B", t.craft().boots(), "X", t.craft().ingredient()),
			"result", stack(t));
	}

	/**
	 * The inventory_changed criterion for the wolf armor stack of a tier. The tier id in custom_data is the test.
	 * Iron and chainmail share a base item, and a vanilla horse armor has no custom_data. The predicate matches a
	 * part of the value, so the other keys do not matter.
	 */
	public static JsonObject hasWolfArmor(Tier t) {
		return inventoryChanged(obj("items", t.base(),
			"predicates", obj("minecraft:custom_data", obj("tier", t.id()))));
	}

	private static JsonObject inventoryChanged(JsonObject item) {
		return obj("trigger", "minecraft:inventory_changed", "conditions", obj("items", array(item)));
	}

	private static JsonObject hasItem(String item) {
		return inventoryChanged(obj("items", item));
	}

	private static JsonObject hasTheRecipe(String recipe) {
		return obj("trigger", "minecraft:recipe_unlocked", "conditions", obj("recipes", array(recipe)));
	}

	/** An advancement without display and parent. Any one criterion completes it. The reward is one recipe. */
	private static JsonObject recipeAdvancement(String recipe, JsonObject criteria) {
		JsonArray group = new JsonArray();
		criteria.keySet().forEach(group::add);
		return obj("criteria", criteria, "requirements", array(group), "rewards", obj("recipes", array(recipe)));
	}

	/**
	 * The advancement that unlocks the crafting recipe of a tier. It has no display, so it gives no toast, no tab
	 * entry and no packet to a vanilla client.
	 */
	public static JsonObject recipeAdvancement(Tier t) {
		if (t.craft() == null) {
			throw new IllegalArgumentException("The tier " + t.id() + " has no crafting recipe");
		}
		String recipe = "wolfarmor:" + t.item();
		return recipeAdvancement(recipe, obj("has_wolf_armor", hasWolfArmor(t),
			"has_helmet", hasItem(t.craft().helmet()), "has_boots", hasItem(t.craft().boots()),
			"has_the_recipe", hasTheRecipe(recipe)));
	}

	/** The advancement of the netherite smithing recipe. The base of that recipe is the diamond wolf armor. */
	public static JsonObject smithingAdvancement() {
		String recipe = "minecraft:netherite_horse_armor_smithing";
		return recipeAdvancement(recipe, obj("has_wolf_armor", hasWolfArmor(tier("netherite")),
			"has_diamond_wolf_armor", hasWolfArmor(tier("diamond")), "has_the_recipe", hasTheRecipe(recipe)));
	}

	/** A loot table with one stack of the tier. Other data packs may reference it as a loot_table entry. */
	public static JsonObject lootTable(Tier t) {
		return obj("pools", array(obj("rolls", 1, "entries", array(obj("type", "minecraft:item", "name", t.base(),
			"modifier", obj("type", "minecraft:set_components", "components", components(t)))))));
	}

	/**
	 * The pool that the dungeon chests get. It has 1 to 3 rolls, with nothing at weight 60, iron armor at 15, golden armor
	 * at 10 and diamond armor at 5. DungeonLoot adds it to chests/simple_dungeon.
	 */
	public static JsonObject dungeonPool() {
		JsonArray entries = array(obj("type", "minecraft:empty", "weight", 60));
		for (Object[] row : new Object[][] {{"iron", 15}, {"golden", 10}, {"diamond", 5}}) {
			Tier t = tier((String) row[0]);
			entries.add(obj("type", "minecraft:item", "name", t.base(), "weight", row[1],
				"modifier", obj("type", "minecraft:set_components", "components", components(t))));
		}
		return obj("rolls", obj("type", "minecraft:uniform", "min", 1, "max", 3), "entries", entries);
	}

	/**
	 * The pool that the stronghold corridor and crossing chests get. It has 1 roll, with nothing at weight 70, iron armor at
	 * 15, golden armor at 10 and diamond armor at 5. The armor gets random enchantments at levels 20 to 39, from the
	 * enchantments that vanilla allows in random loot. Only the enchantments of the tag wolfarmor:wolf_armor apply.
	 * DungeonLoot adds it to both tables.
	 */
	public static JsonObject enchantedPool() {
		return enchantedPool(70, obj("type", "minecraft:uniform", "min", 20, "max", 39),
			new Object[][] {{"iron", 15}, {"golden", 10}, {"diamond", 5}});
	}

	/**
	 * The pool that the village armorer chests get. It has 1 roll, with nothing at weight 75, iron armor at 15 and
	 * golden armor at 10. The armor has no enchantments. DungeonLoot adds it to the table.
	 */
	public static JsonObject blacksmithPool() {
		return enchantedPool(75, null, new Object[][] {{"iron", 15}, {"golden", 10}});
	}

	/**
	 * The entries of the rare trial chamber vault tables. DungeonLoot adds the entries to the vanilla pool, so one roll
	 * gives one item, and the wolf armor competes with the other items. The rare table gets iron armor and diamond
	 * armor at weight 2. The ominous table gets diamond armor at weight 3. The armor has enchantments in the band of the
	 * vanilla gear of the same material in the same table. These are levels 0 to 10 for iron, levels 5 to 15 for diamond
	 * and levels 10 to 20 for diamond in the ominous table. The common vault tables get no wolf armor.
	 */
	public static List<JsonObject> vaultRareEntries() {
		return List.of(armorEntry(tier("iron"), 2, obj("type", "minecraft:uniform", "min", 0, "max", 10)),
			armorEntry(tier("diamond"), 2, obj("type", "minecraft:uniform", "min", 5, "max", 15)));
	}

	public static JsonObject vaultOminousRareEntry() {
		return armorEntry(tier("diamond"), 3, obj("type", "minecraft:uniform", "min", 10, "max", 20));
	}

	/** The pool that the village tannery chests get. It has 1 roll, with nothing at weight 70 and leather armor at 30. */
	public static JsonObject tanneryPool() {
		return enchantedPool(70, null, new Object[][] {{"leather", 30}});
	}

	/** The pool that the ruined portal chests get. It has 1 roll, with nothing at weight 60 and golden armor at 40. */
	public static JsonObject ruinedPortalPool() {
		return enchantedPool(60, 15, new Object[][] {{"golden", 40}});
	}

	/**
	 * The pool that the end city chests get. It has 1 roll, with nothing at weight 60, iron armor at 20 and diamond armor
	 * at 40. The iron armor gets enchantments at levels 20 to 39, as the vanilla iron gear of that table. The diamond
	 * armor gets enchantments at levels 30 to 39.
	 */
	public static JsonObject endCityPool() {
		JsonArray entries = array(obj("type", "minecraft:empty", "weight", 60),
			armorEntry(tier("iron"), 20, obj("type", "minecraft:uniform", "min", 20, "max", 39)),
			armorEntry(tier("diamond"), 40, obj("type", "minecraft:uniform", "min", 30, "max", 39)));
		return obj("rolls", 1, "entries", entries);
	}

	/**
	 * The pool that the bastion treasure chests get. It has 1 roll, with nothing at weight 50 and diamond armor at 50. The
	 * armor has random damage of 80% to 100% and random enchantments, as the vanilla diamond armor of that table has.
	 */
	public static JsonObject bastionTreasurePool() {
		return bastionPool("diamond", 0.8, 1.0, true);
	}

	/**
	 * The pool that the bastion bridge chests get. It has 1 roll, with nothing at weight 50 and golden armor at 50. The
	 * armor has random enchantments and no damage, as the vanilla golden armor of that table has.
	 */
	public static JsonObject bastionBridgePool() {
		return bastionPool("golden", -1, -1, true);
	}

	/**
	 * The pool that the other bastion chests get. It has 1 roll, with nothing at weight 50 and un-enchanted golden armor at
	 * 50. The armor has random damage of 10% to 90%, as the other damaged items of that table have.
	 */
	public static JsonObject bastionOtherPool() {
		return bastionPool("golden", 0.1, 0.9, false);
	}

	/** A bastion pool. A negative minDamage leaves the armor undamaged. If enchant is true, the enchantments are random. */
	private static JsonObject bastionPool(String tierId, double minDamage, double maxDamage, boolean enchant) {
		Tier t = tier(tierId);
		JsonArray modifier = array(obj("type", "minecraft:set_components", "components", components(t)));
		if (minDamage >= 0) {
			modifier.add(obj("type", "minecraft:set_damage",
				"damage", obj("type", "minecraft:uniform", "min", minDamage, "max", maxDamage)));
		}
		if (enchant) {
			modifier.add(obj("type", "minecraft:enchant_randomly", "options", "#minecraft:on_random_loot"));
		}
		return obj("rolls", 1, "entries", array(obj("type", "minecraft:empty", "weight", 50),
			obj("type", "minecraft:item", "name", t.base(), "weight", 50, "modifier", modifier)));
	}

	/** The pool that the ancient city chests get. It has 1 roll, with nothing at weight 70 and diamond armor at 30. */
	public static JsonObject ancientCityPool() {
		return enchantedPool(70, 20, new Object[][] {{"diamond", 30}});
	}

	/**
	 * The pool that the common chests of an abandoned camp get. It has 1 roll, with nothing at 70 and leather at 30. The
	 * leather armor has random dyes.
	 */
	public static JsonObject campCommonPool() {
		return enchantedPool(70, null, true, new Object[][] {{"leather", 30}});
	}

	/**
	 * The pool that the secret chests of an abandoned camp get. It has 1 roll, with nothing at 60 and copper at 40. The
	 * copper armor has enchantments at level 10.
	 */
	public static JsonObject campSecretPool() {
		return enchantedPool(60, 10, new Object[][] {{"copper", 40}});
	}

	/**
	 * The pool that the nether fortress chests get. It has 1 roll, with nothing at weight 70, iron armor at 15, golden
	 * armor at 10 and diamond armor at 5. The armor has no enchantments, because the vanilla table has no enchanted item.
	 */
	public static JsonObject netherBridgePool() {
		return enchantedPool(70, null, new Object[][] {{"iron", 15}, {"golden", 10}, {"diamond", 5}});
	}

	/** The pool that the woodland mansion chests get. It has 1 roll, with nothing at weight 70 and diamond armor at 30. */
	public static JsonObject mansionPool() {
		return enchantedPool(70, null, new Object[][] {{"diamond", 30}});
	}

	/** The tiers that the armorer sells, in the order of the villager level. Each one mirrors a vanilla chestplate trade. */
	public static final List<String> ARMORER_TIERS = List.of("iron", "chainmail", "diamond");

	/** The villager level of the armorer trade of a tier. Iron is 1, chainmail is 3 and diamond is 5. */
	public static int armorerLevel(String tierId) {
		return switch (tierId) {
			case "iron" -> 1;
			case "chainmail" -> 3;
			case "diamond" -> 5;
			default -> throw new IllegalArgumentException("The armorer has no trade for " + tierId);
		};
	}

	/**
	 * The armorer trade of a tier. It has the price, the uses and the experience of the vanilla chestplate trade of the
	 * same villager level. The diamond armor has random enchantments, as the vanilla diamond chestplate has.
	 */
	public static JsonObject armorerTrade(String tierId) {
		Tier t = tier(tierId);
		JsonObject trade = obj("gives", stack(t), "reputation_discount", 0.2);
		switch (tierId) {
			case "iron" -> {
				trade.add("wants", obj("id", "minecraft:emerald", "count", 9));
				trade.addProperty("max_uses", 12);
			}
			case "chainmail" -> {
				trade.add("wants", obj("id", "minecraft:emerald", "count", 4));
				trade.addProperty("max_uses", 12);
				trade.addProperty("xp", 10);
			}
			case "diamond" -> {
				trade.add("wants", obj("id", "minecraft:emerald", "count", 16));
				trade.addProperty("max_uses", 3);
				trade.addProperty("xp", 30);
				trade.add("given_item_modifier", array(
					obj("type", "minecraft:enchant_with_levels", "include_additional_cost_component", true,
						"levels", obj("type", "minecraft:uniform", "min", 5, "max", 19),
						"options", "#minecraft:on_traded_equipment"),
					obj("type", "minecraft:filtered",
						"item_filter", obj("items", t.base(), "predicates",
							obj("minecraft:enchantments", array(new JsonObject()))),
						"on_fail", obj("type", "minecraft:discard"))));
			}
			default -> throw new IllegalArgumentException("The armorer has no trade for " + tierId);
		}
		return trade;
	}

	/** The villager level of the leatherworker trade. The vanilla dyed leather horse armor trade sits at this level. */
	public static final List<Integer> LEATHERWORKER_LEVELS = List.of(4);

	/**
	 * The leatherworker trade of the leather armor. It has the price, the uses and the random dyes of the vanilla dyed
	 * leather horse armor trade. The stack has no dyed color, so the random dyes do not mix with the default brown.
	 */
	public static JsonObject leatherworkerTrade() {
		Tier t = tier("leather");
		JsonObject gives = stack(t);
		gives.getAsJsonObject("components").remove("minecraft:dyed_color");
		return obj("gives", gives, "max_uses", 12, "reputation_discount", 0.2,
			"wants", obj("id", "minecraft:emerald", "count", 6),
			"given_item_modifier", array(
				obj("type", "minecraft:set_random_dyes", "number_of_dyes", obj("type", "minecraft:add", "inputs",
					array(1, obj("type", "minecraft:binomial", "n", 2, "p", 0.75)))),
				obj("type", "minecraft:filtered",
					"item_filter", obj("items", t.base(), "predicates", obj("minecraft:dyed_color", new JsonObject())),
					"on_fail", obj("type", "minecraft:discard"))));
	}

	/** A pool of one roll. A null levels value leaves the armor un-enchanted. */
	private static JsonObject enchantedPool(int emptyWeight, Object levels, Object[][] rows) {
		return enchantedPool(emptyWeight, levels, false, rows);
	}

	/** As above. If randomDyes is true, a dyeable armor gets random dyes. */
	private static JsonObject enchantedPool(int emptyWeight, Object levels, boolean randomDyes, Object[][] rows) {
		JsonArray entries = array(obj("type", "minecraft:empty", "weight", emptyWeight));
		for (Object[] row : rows) {
			entries.add(armorEntry(tier((String) row[0]), row[1], levels, randomDyes));
		}
		return obj("rolls", 1, "entries", entries);
	}

	/** A loot entry of one armor stack of the tier. A null levels value leaves the armor un-enchanted. */
	private static JsonObject armorEntry(Tier t, Object weight, Object levels) {
		return armorEntry(t, weight, levels, false);
	}

	/**
	 * A loot entry of one armor stack of the tier. If randomDyes is true, the stack has no default dye and gets 1 to 3
	 * random dyes, as the vanilla leatherworker trade gives them.
	 */
	private static JsonObject armorEntry(Tier t, Object weight, Object levels, boolean randomDyes) {
		JsonObject components = components(t);
		if (randomDyes) {
			components.remove("minecraft:dyed_color");
		}
		JsonArray modifier = array(obj("type", "minecraft:set_components", "components", components));
		if (randomDyes) {
			modifier.add(obj("type", "minecraft:set_random_dyes", "number_of_dyes",
				obj("type", "minecraft:add", "inputs", array(1, obj("type", "minecraft:binomial", "n", 2, "p", 0.75)))));
		}
		if (levels != null) {
			modifier.add(obj("type", "minecraft:enchant_with_levels", "levels", levels,
				"options", "#minecraft:on_random_loot"));
		}
		return obj("type", "minecraft:item", "name", t.base(), "weight", weight, "modifier", modifier);
	}

	/**
	 * Override of the vanilla netherite horse armor smithing recipe. The result has no components, so the recipe copies
	 * the components of the base. NetheriteUpgrade turns a wolf armor result into the netherite tier.
	 */
	public static JsonObject netheriteSmithing() {
		return obj("type", "minecraft:smithing_transform", "template", "minecraft:netherite_upgrade_smithing_template",
			"base", "minecraft:diamond_horse_armor", "addition", "#minecraft:netherite_tool_materials",
			"result", obj("id", "minecraft:netherite_horse_armor"));
	}
}
