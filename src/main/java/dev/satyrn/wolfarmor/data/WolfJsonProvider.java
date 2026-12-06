// Writes the JSON of the data pack and of the resource pack from the tier table. The files are recipes, loot tables,
// item tags, advancements, equipment assets, item model definitions, item models, sounds and the lang file.
package dev.satyrn.wolfarmor.data;

import dev.satyrn.wolfarmor.data.WolfTiers.Tier;
import dev.satyrn.wolfarmor.world.inventory.PlainLayout;
import static dev.satyrn.wolfarmor.data.WolfTiers.array;
import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

public final class WolfJsonProvider implements DataProvider {
	/** The names of the howl sound files in assets/wolfarmor/sounds/wolf. The audio files are hand made. */
	private static final List<String> HOWLS = List.of("howl1", "howl2");

	/** The folder of the placeholder models and textures, inside models/item and textures/item. */
	private static final String PLACEHOLDER_FOLDER = "gui/container/slot/";
	/** The model and texture id of a placeholder, up to the texture name. */
	private static final String PLACEHOLDER_PATH = "item/" + PLACEHOLDER_FOLDER;

	private final PackOutput output;

	public WolfJsonProvider(PackOutput output) {
		this.output = output;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		List<CompletableFuture<?>> saves = new ArrayList<>();
		this.data(cache, saves);
		this.assets(cache, saves);
		return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
	}

	private void save(CachedOutput cache, List<CompletableFuture<?>> saves, PackOutput.Target target, String kind,
		String namespace, String path, JsonElement json) {
		PackOutput.PathProvider provider = this.output.createPathProvider(target, kind);
		saves.add(DataProvider.saveStable(cache, json, provider.json(Identifier.fromNamespaceAndPath(namespace, path))));
	}

	private void data(CachedOutput cache, List<CompletableFuture<?>> saves) {
		PackOutput.Target data = PackOutput.Target.DATA_PACK;
		for (Tier tier : WolfTiers.TIERS) {
			if (tier.craft() != null) {
				this.save(cache, saves, data, "recipe", "wolfarmor", tier.item(), WolfTiers.recipe(tier));
			}
			// For other data packs: {"type":"minecraft:loot_table","value":"wolfarmor:item/iron_wolf_armor"}
			this.save(cache, saves, data, "loot_table", "wolfarmor", "item/" + tier.item(), WolfTiers.lootTable(tier));
		}
		this.save(cache, saves, data, "recipe", "minecraft", "netherite_horse_armor_smithing",
			WolfTiers.netheriteSmithing());

		// The armorer sells iron, chainmail and diamond wolf armor. Each trade sits in the tag of its villager level.
		// The leatherworker sells leather wolf armor at the level of the vanilla leather horse armor trade.
		for (int level : WolfTiers.LEATHERWORKER_LEVELS) {
			String path = "leatherworker/" + level + "/emerald_dyed_leather_wolf_armor";
			this.save(cache, saves, data, "villager_trade", "wolfarmor", path, WolfTiers.leatherworkerTrade());
			this.save(cache, saves, data, "tags/villager_trade", "minecraft", "leatherworker/level_" + level,
				tag("wolfarmor:" + path));
		}
		for (int level = 1; level <= 5; level += 2) {
			List<String> trades = new ArrayList<>();
			for (String tierId : WolfTiers.ARMORER_TIERS) {
				if (WolfTiers.armorerLevel(tierId) == level) {
					String path = "armorer/" + level + "/emerald_" + tierId + "_wolf_armor";
					this.save(cache, saves, data, "villager_trade", "wolfarmor", path, WolfTiers.armorerTrade(tierId));
					trades.add("wolfarmor:" + path);
				}
			}
			this.save(cache, saves, data, "tags/villager_trade", "minecraft", "armorer/level_" + level,
				tag(trades.toArray(String[]::new)));
		}

		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/armor", tag(
			"minecraft:wolf_armor", "minecraft:leather_horse_armor", "minecraft:copper_horse_armor",
			"minecraft:iron_horse_armor", "minecraft:golden_horse_armor", "minecraft:diamond_horse_armor",
			"minecraft:netherite_horse_armor"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/chest", tag(
			"minecraft:chest", "minecraft:trapped_chest", "minecraft:ender_chest"));
		// The items that the main hand slot of a wolf accepts. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/main_hand", tag(
			"#minecraft:axes", "#minecraft:swords", "#minecraft:spears", "minecraft:trident", "minecraft:mace",
			"#minecraft:wolf_food"));
		// How the wolf holds an item and how the item lies on its back. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/held/as_sword", tag("#minecraft:swords"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/held/as_spear", tag("#minecraft:spears"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/held/as_trident", tag("minecraft:trident"));
		// How an item lies on the back of the wolf. A data pack may add more. A bow or crossbow from a mod that no tag
		// lists lies like a bow.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/on_back/slung", tag(
			"minecraft:bow", "#minecraft:swords", "minecraft:mace"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/on_back/polearm", tag(
			"#minecraft:spears", "minecraft:trident"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/on_back/shield", tag("minecraft:shield"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/on_back/angle_offset_slung", tag(
			"minecraft:crossbow"));
		// The items that the off hand slot of a wolf accepts. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/off_hand", tag(
			"#wolfarmor:equipment/charms", "minecraft:shield"));
		// The items that the wolf holds by the handle in its mouth, like an axe. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/held/by_handle", tag(
			"#minecraft:axes", "#minecraft:pickaxes", "#minecraft:shovels", "#minecraft:hoes", "minecraft:mace"));
		// The items in the chest that hang from the side of the wolf. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/on_back/hung_from_side", tag(
			"#minecraft:axes", "#minecraft:pickaxes", "#minecraft:shovels", "#minecraft:hoes"));
		// Items that hang from the collar of a wolf. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "equipment/charms", tag(
			"minecraft:totem_of_undying", "minecraft:bell"));

		// Hostile mobs that an aggressive wolf does not scan for, because it cannot win. A command, an attack on the owner
		// and an attack on the wolf still make the wolf fight. A data pack may add more.
		this.save(cache, saves, data, "tags/entity_type", "wolfarmor", "aggressive_wolf_ignores", tag(
			"minecraft:warden", "minecraft:wither", "minecraft:ender_dragon", "minecraft:elder_guardian"));

		// The enchantments that a wolf armor stack accepts. WolfEnchantments reads this tag. A data pack may add more.
		this.save(cache, saves, data, "tags/enchantment", "wolfarmor", "wolf_armor", wolfArmorEnchantments());

		// Mangudai. It is a treasure enchantment that villagers may trade. It is not in in_enchanting_table, because it is
		// too strong.
		this.save(cache, saves, data, "enchantment", "wolfarmor", "mangudai", MangudaiJson.enchantment());
		this.save(cache, saves, data, "tags/item/enchantable", "wolfarmor", "mangudai", MangudaiJson.tag(
			"minecraft:bow", "minecraft:crossbow", "minecraft:trident", "#minecraft:spears"));
		this.save(cache, saves, data, "tags/enchantment/exclusive_set", "wolfarmor", "mangudai", MangudaiJson.tag(
			"minecraft:loyalty", "minecraft:riptide"));
		this.save(cache, saves, data, "tags/enchantment", "minecraft", "treasure", MangudaiJson.tag(
			"wolfarmor:mangudai"));
		this.save(cache, saves, data, "tags/enchantment", "minecraft", "tradeable", MangudaiJson.tag(
			"wolfarmor:mangudai"));

		// WolfAdvancements awards both. The trigger is impossible, so nothing else can.
		this.save(cache, saves, data, "advancement", "wolfarmor", "armor_up",
			advancement("minecraft:wolf_armor", "Armor Up!", "Equip a wolf with armor", "wolf_equipped"));
		this.save(cache, saves, data, "advancement", "wolfarmor", "wolf_pack",
			advancement("minecraft:chest", "Wolf Pack", "Give a wolf some inventory space", "wolf_backpack"));
	}

	private void assets(CachedOutput cache, List<CompletableFuture<?>> saves) {
		PackOutput.Target assets = PackOutput.Target.RESOURCE_PACK;
		// One image per layer. The game draws the vanilla glint on the first layer only, so the belt, straps and plates are
		// one image. Leather keeps its overlay as a second layer, because the base is dyed and the overlay is not.
		for (Tier tier : WolfTiers.TIERS) {
			JsonObject layer = obj("texture", "wolfarmor:" + tier.id());
			if (tier.dyeable()) {
				layer.add("dyeable", obj("color_when_undyed", WolfTiers.LEATHER_BROWN));
			}
			JsonArray layers = array(layer);
			if (tier.dyeable()) {
				layers.add(obj("texture", "wolfarmor:" + tier.id() + "_overlay"));
			}
			this.save(cache, saves, assets, "equipment", "wolfarmor", tier.id(), obj("layers", obj("wolf_body", layers)));

			JsonObject textures = obj("layer0", "wolfarmor:item/" + tier.item());
			JsonObject entry = obj("type", "minecraft:model", "model", "wolfarmor:item/" + tier.item());
			if (tier.dyeable()) {
				textures.addProperty("layer1", "wolfarmor:item/" + tier.item() + "_overlay");
				entry.add("tints", array(obj("type", "minecraft:dye", "default", WolfTiers.LEATHER_BROWN),
					obj("type", "minecraft:constant", "value", -1)));
			}
			this.save(cache, saves, assets, "models/item", "wolfarmor", tier.item(),
				obj("parent", "minecraft:item/generated", "textures", textures));
			this.save(cache, saves, assets, "items", "wolfarmor", tier.item(), obj("model", entry));
		}

		// Placeholders of the plain wolf menu. Each one has a model and an item definition.
		for (String texture : PlainLayout.TEXTURES) {
			this.save(cache, saves, assets, "models/item", "wolfarmor", PLACEHOLDER_FOLDER + texture,
				placeholderModel(texture));
			this.save(cache, saves, assets, "items", "wolfarmor", texture + "_slot", placeholderDefinition(texture));
		}

		// The chest of a wolf for a client without the mod. It has one item model for each pack, with the boxes of
		// WolfChestModel. The ender chest has its own models. The models use the entity textures directly, through the
		// item atlas.
		for (String kind : List.of("wolf_chest", "wolf_ender_chest")) {
			String texture = kind.equals("wolf_chest") ? "wolfarmor:entity/wolf/chest" : "wolfarmor:entity/wolf/ender_chest";
			this.save(cache, saves, assets, "models/item", "wolfarmor", kind + "_right", BoxModel.model(
				texture, 16, 32, new BoxModel.Box(0, 0, 3, -2, 0, 2, 2, 5),
				new BoxModel.Box(0, 7, 3, 0, 0, 3, 4, 5)));
			this.save(cache, saves, assets, "models/item", "wolfarmor", kind + "_left", BoxModel.model(
				texture, 16, 32, new BoxModel.Box(0, 16, -5, -2, 0, 2, 2, 5),
				new BoxModel.Box(0, 23, -6, 0, 0, 3, 4, 5)));
			for (String pack : List.of(kind + "_right", kind + "_left")) {
				this.save(cache, saves, assets, "items", "wolfarmor", pack,
					obj("model", obj("type", "minecraft:model", "model", "wolfarmor:item/" + pack)));
			}
		}

		// The Mangudai rider for a client without the mod. It has a model with the boxes of RiderBoxes, and the pull stages
		// of the weapon that it holds. The models use the entity textures directly.
		for (dev.satyrn.wolfarmor.world.entity.animal.wolf.mangudai.MangudaiKind kind : MangudaiJson.RIDERS) {
			String name = dev.satyrn.wolfarmor.world.entity.RiderBoxes.modelName(kind);
			this.save(cache, saves, assets, "models/item", "wolfarmor", name, MangudaiJson.riderModel(kind, false));
			if (!dev.satyrn.wolfarmor.world.entity.RiderBoxes.outerParts(kind).isEmpty()) {
				this.save(cache, saves, assets, "models/item", "wolfarmor", name + "_outer", MangudaiJson.riderModel(kind, true));
			}
			this.save(cache, saves, assets, "items", "wolfarmor", name, MangudaiJson.riderDefinition(kind));
		}
		// The item atlas needs the entity textures of the riders as single sources.
		this.save(cache, saves, assets, "atlases", "minecraft", "items", MangudaiJson.itemAtlas());
		MangudaiJson.PULL_MODELS.forEach((name, model) ->
			this.save(cache, saves, assets, "items", "wolfarmor", name, MangudaiJson.definition(model)));

		// Wolf howl. It is an own sound event, because minecraft:entity.wolf.howl no longer exists.
		JsonArray sounds = new JsonArray();
		HOWLS.forEach(name -> sounds.add("wolfarmor:wolf/" + name));
		JsonObject howl = obj("subtitle", "subtitles.wolfarmor.wolf_howl", "sounds", sounds);
		// sounds.json is in the namespace folder, not in a kind folder.
		saves.add(DataProvider.saveStable(cache, obj("wolf.howl", howl),
			this.output.getOutputFolder(assets).resolve("wolfarmor/sounds.json")));
		this.save(cache, saves, assets, "lang", "wolfarmor", "en_us",
			obj("subtitles.wolfarmor.wolf_howl", "Wolf howls", "enchantment.wolfarmor.mangudai", "Mangudai",
				// The config screen. An option label and tooltip are optional. The screen shows the key and the Javadoc.
				"wolfarmor.config.title", "Wolf Armor and Storage",
				"wolfarmor.config.common", "Common options",
				"wolfarmor.config.remote", "The server owns its options. Edit the config file on the server.",
				"wolfarmor.config.reset", "Reset",
				"wolfarmor.config.failed", "Save failed",
				"wolfarmor.config.option.hunger", "Hunger",
				"wolfarmor.config.option.auto_eat", "Auto Eat",
				"wolfarmor.config.option.starvation", "Starvation",
				"wolfarmor.config.option.show_health", "Show Health",
				"wolfarmor.config.option.status_in_nameplate", "Status In Name",
				"wolfarmor.config.option.howl", "Full Moon Howls",
				"wolfarmor.config.option.display_entities", "Display Entities",
				"wolfarmor.config.option.mangudai", "Mangudai",
				"wolfarmor.config.option.ender_chests", "Ender Chests"));
	}

	/**
	 * The model of a placeholder. It is one flat square with the texture. The GUI scales it from 16 to 18 pixels to fill a
	 * slot. The front light keeps the color of the texture.
	 */
	static JsonObject placeholderModel(String texture) {
		JsonObject face = obj("uv", array(0, 0, 16, 16), "texture", "#0");
		JsonObject element = obj("from", array(0, 0, 8), "to", array(16, 16, 8), "faces", obj("south", face));
		return obj("gui_light", "front", "textures", obj("0", "wolfarmor:" + PLACEHOLDER_PATH + texture),
			"elements", array(element), "display", obj("gui", obj("scale", array(1.125, 1.125, 1))));
	}

	/** The item definition of a placeholder. The model is larger than 16 pixels, so it must draw outside its area. */
	static JsonObject placeholderDefinition(String texture) {
		return obj("oversized_in_gui", true,
			"model", obj("type", "minecraft:model", "model", "wolfarmor:" + PLACEHOLDER_PATH + texture));
	}

	/**
	 * The tag of the enchantments that wolf armor accepts. Aqua Affinity and Swift Sneak are out, because a wolf has no
	 * attribute for them. Weapon and tool enchantments are out of scope.
	 */
	public static JsonObject wolfArmorEnchantments() {
		return tag("minecraft:protection", "minecraft:fire_protection", "minecraft:blast_protection",
			"minecraft:projectile_protection", "minecraft:feather_falling", "minecraft:thorns", "minecraft:respiration",
			"minecraft:depth_strider", "minecraft:frost_walker", "minecraft:soul_speed", "minecraft:unbreaking",
			"minecraft:mending", "minecraft:vanishing_curse", "minecraft:binding_curse");
	}

	private static JsonObject tag(String... values) {
		JsonArray list = new JsonArray();
		for (String value : values) {
			list.add(value);
		}
		return obj("replace", false, "values", list);
	}

	private static JsonObject advancement(String icon, String title, String description, String criterion) {
		return obj("display", obj("icon", obj("id", icon), "title", obj("text", title),
				"description", obj("text", description), "frame", "task", "show_toast", true, "announce_to_chat", true),
			"parent", "minecraft:husbandry/tame_an_animal",
			"criteria", obj(criterion, obj("trigger", "minecraft:impossible")));
	}

	@Override
	public String getName() {
		return "Wolf Armor data and assets";
	}
}
