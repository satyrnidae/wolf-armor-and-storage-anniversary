// Writes the JSON of the data pack and of the resource pack from the tier table: recipes, loot tables, item tags,
// advancements, equipment assets, item model definitions, item models, sounds and the lang file.
package dev.satyrn.wolfarmor.datagen;

import static dev.satyrn.wolfarmor.datagen.WolfTiers.array;
import static dev.satyrn.wolfarmor.datagen.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.datagen.WolfTiers.Tier;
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

		this.save(cache, saves, data, "tags/item", "wolfarmor", "wolf_armor", tag(
			"minecraft:wolf_armor", "minecraft:leather_horse_armor", "minecraft:copper_horse_armor",
			"minecraft:iron_horse_armor", "minecraft:golden_horse_armor", "minecraft:diamond_horse_armor",
			"minecraft:netherite_horse_armor"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "wolf_chests", tag(
			"minecraft:chest", "minecraft:trapped_chest"));
		// Items that hang from the collar of a wolf. A data pack may add more.
		this.save(cache, saves, data, "tags/item", "wolfarmor", "charms", tag(
			"minecraft:totem_of_undying", "minecraft:bell"));
		this.save(cache, saves, data, "tags/item", "wolfarmor", "wolf_food", tag(
			"minecraft:beef", "minecraft:cooked_beef", "minecraft:chicken", "minecraft:cooked_chicken",
			"minecraft:mutton", "minecraft:cooked_mutton", "minecraft:porkchop", "minecraft:cooked_porkchop",
			"minecraft:rabbit", "minecraft:cooked_rabbit", "minecraft:rotten_flesh"));

		// WolfAdvancements awards both. The trigger is impossible, so nothing else can.
		this.save(cache, saves, data, "advancement", "wolfarmor", "armor_up",
			advancement("minecraft:wolf_armor", "Armor Up!", "Equip a wolf with armor", "wolf_equipped"));
		this.save(cache, saves, data, "advancement", "wolfarmor", "wolf_pack",
			advancement("minecraft:chest", "Wolf Pack", "Give a wolf some inventory space", "wolf_backpack"));
	}

	private void assets(CachedOutput cache, List<CompletableFuture<?>> saves) {
		PackOutput.Target assets = PackOutput.Target.RESOURCE_PACK;
		// One image per layer. The vanilla glint is drawn on the first layer only, so the belt, straps and plates are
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

		// Wolf howl. It is an own sound event, because minecraft:entity.wolf.howl no longer exists.
		JsonArray sounds = new JsonArray();
		HOWLS.forEach(name -> sounds.add("wolfarmor:wolf/" + name));
		JsonObject howl = obj("subtitle", "subtitles.wolfarmor.wolf_howl", "sounds", sounds);
		// sounds.json is in the namespace folder, not in a kind folder.
		saves.add(DataProvider.saveStable(cache, obj("wolf.howl", howl),
			this.output.getOutputFolder(assets).resolve("wolfarmor/sounds.json")));
		this.save(cache, saves, assets, "lang", "wolfarmor", "en_us",
			obj("subtitles.wolfarmor.wolf_howl", "Wolf howls"));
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
