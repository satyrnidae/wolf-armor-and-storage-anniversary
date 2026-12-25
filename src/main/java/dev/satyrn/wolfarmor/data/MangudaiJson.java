// The JSON of the Mangudai enchantment and of its tags. The enchantment is data driven, so a client without the mod
// can join. It has no effect for a player. The wolf code reads it by id.
package dev.satyrn.wolfarmor.data;

import static dev.satyrn.wolfarmor.data.ArmorTiers.array;
import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestTextureLookup;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import dev.satyrn.wolfarmor.world.entity.RiderBoxes;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;

public final class MangudaiJson {
	/** The enchantment cost range for the base cost of the enchantment. */
	public static final int MIN_COST = 26;
	public static final int MAX_COST = 50;
	public static final int ANVIL_COST = 8;

	private MangudaiJson() {
	}

	/**
	 * The pool that the pillager outpost chests get. It has a 3 in 100 chance of one Mangudai enchanted book.
	 * DungeonLoot adds it to chests/pillager_outpost.
	 */
	public static JsonObject outpostPool() {
		return obj("rolls", 1, "entries", array(
			obj("type", "minecraft:empty", "weight", 97),
			obj("type", "minecraft:item", "name", "minecraft:enchanted_book", "weight", 3,
				"modifier", obj("type", "minecraft:set_components", "components",
					obj("minecraft:stored_enchantments", obj("wolfarmor:mangudai", 1))))));
	}

	/** The enchantment file. It has no effect components. */
	public static JsonObject enchantment() {
		return obj(
			"description", obj("translate", "enchantment.wolfarmor.mangudai", "fallback", "Mangudai"),
			"supported_items", "#wolfarmor:enchantable/mangudai",
			"exclusive_set", "#wolfarmor:exclusive_set/mangudai",
			"weight", 1,
			"max_level", 1,
			"min_cost", obj("base", MIN_COST, "per_level_above_first", 0),
			"max_cost", obj("base", MAX_COST, "per_level_above_first", 0),
			"anvil_cost", ANVIL_COST,
			"slots", array("mainhand"));
	}

	/** The item models that show a bow or a crossbow in a pull stage. The key is the name of the item definition. */
	public static final java.util.Map<String, String> PULL_MODELS = java.util.Map.of(
		"mangudai_bow_pull_0", "minecraft:item/bow_pulling_0",
		"mangudai_bow_pull_1", "minecraft:item/bow_pulling_1",
		"mangudai_bow_pull_2", "minecraft:item/bow_pulling_2",
		"mangudai_crossbow_pull_0", "minecraft:item/crossbow_pulling_0",
		"mangudai_crossbow_pull_1", "minecraft:item/crossbow_pulling_1",
		"mangudai_crossbow_pull_2", "minecraft:item/crossbow_pulling_2",
		"mangudai_crossbow_arrow", "minecraft:item/crossbow_arrow");

	/** The entity texture of the rider of a kind. The item model uses it directly, through the item atlas. */
	public static String riderTexture(MangudaiKind kind, boolean outer) {
		return switch (kind) {
			case CROSSBOW -> "wolfarmor:entity/wolf/mangudai/pillager_baby";
			case SPEAR -> "wolfarmor:entity/wolf/mangudai/goblin";
			case TRIDENT -> outer ? "minecraft:entity/zombie/drowned_outer_layer_baby" : "minecraft:entity/zombie/drowned_baby";
			default -> "wolfarmor:entity/wolf/mangudai/skeleton_baby";
		};
	}

	/**
	 * The item model of the rider of a kind for a client without the mod. It has the boxes of RiderBoxes in the frame of
	 * the entity model, as the chest packs do. The limbs have a fixed pose. The outer layer is the second model of the
	 * drowned. The client model draws both sides of each face, so each upright box has its inner faces too.
	 */
	public static JsonObject riderModel(MangudaiKind kind, boolean outer) {
		java.util.List<BoxModel.Box> boxes = new java.util.ArrayList<>();
		for (RiderBoxes.Part part : RiderBoxes.rigParts(kind, outer)) {
			for (RiderBoxes.Box box : part.boxes()) {
				boxes.add(new BoxModel.Box(box.texU(), box.texV(), part.pivotX() + box.x(), part.pivotY() + box.y(),
					part.pivotZ() + box.z(), box.width(), box.height(), box.depth(), box.grow(), box.turned(),
					BoxModel.Box.BACK_ALL));
			}
		}
		return BoxModel.model(riderTexture(kind, outer), RiderBoxes.TEXTURE_SIZE, RiderBoxes.TEXTURE_SIZE,
			boxes.toArray(BoxModel.Box[]::new));
	}

	/** The item definition of the rider of a kind. The drowned has its outer layer as a second model. */
	public static JsonObject riderDefinition(MangudaiKind kind) {
		String name = "wolfarmor:item/" + RiderBoxes.modelName(kind);
		if (RiderBoxes.outerParts(kind).isEmpty()) {
			return definition(name);
		}
		return obj("model", obj("type", "minecraft:composite", "models", array(
			obj("type", "minecraft:model", "model", name),
			obj("type", "minecraft:model", "model", name + "_outer"))));
	}

	/** The riders that have an item model. */
	public static final java.util.List<MangudaiKind> RIDERS =
		java.util.List.of(MangudaiKind.BOW, MangudaiKind.CROSSBOW, MangudaiKind.TRIDENT, MangudaiKind.SPEAR);

	/** The atlas file of the items. It adds the entity textures of the riders and the chests as single sources. */
	public static JsonObject itemAtlas() {
		JsonArray sources = array();
		for (ChestVariant chestVariant : ChestVariant.values()) {
			for (CopperWeatheringStage weathering : ChestTextureLookup.stagesOf(chestVariant)) {
				sources.add(obj("type", "minecraft:single", "resource",
					"wolfarmor:entity/wolf/" + ChestTextureLookup.texture(chestVariant, weathering)));
			}
		}
		for (JsonElement source : array(
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/skeleton_baby"),
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/pillager_baby"),
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/goblin"),
			obj("type", "minecraft:single", "resource", "minecraft:entity/zombie/drowned_baby"),
			obj("type", "minecraft:single", "resource", "minecraft:entity/zombie/drowned_outer_layer_baby"),
			obj("type", "minecraft:single", "resource", QuiverJson.TEXTURES[0]),
			obj("type", "minecraft:single", "resource", QuiverJson.TEXTURES[1]),
			obj("type", "minecraft:single", "resource", QuiverJson.TEXTURES[2]),
			obj("type", "minecraft:single", "resource", QuiverJson.TEXTURES[3]))) {
			sources.add(source);
		}
		return obj("sources", sources);
	}

	/** An item definition that draws one model. */
	public static JsonObject definition(String model) {
		return obj("model", obj("type", "minecraft:model", "model", model));
	}

	/** A tag file with the given values. */
	public static JsonObject tag(String... values) {
		JsonArray list = new JsonArray();
		for (String value : values) {
			list.add(value);
		}
		return obj("replace", false, "values", list);
	}
}
