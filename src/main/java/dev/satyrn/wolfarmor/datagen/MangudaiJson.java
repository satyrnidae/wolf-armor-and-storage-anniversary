// The JSON of the Mangudai enchantment and of its tags. The enchantment is data driven, so a client without the mod
// can join. It has no effect for a player. The wolf code reads it by id.
package dev.satyrn.wolfarmor.datagen;

import static dev.satyrn.wolfarmor.datagen.WolfTiers.array;
import static dev.satyrn.wolfarmor.datagen.WolfTiers.obj;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.display.RiderBoxes;
import dev.satyrn.wolfarmor.storage.MangudaiKind;

public final class MangudaiJson {
	/** The lowest modified level of the enchanting table at which the enchantment is offered. */
	public static final int MIN_COST = 26;
	public static final int MAX_COST = 50;
	public static final int ANVIL_COST = 8;

	private MangudaiJson() {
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
	static String riderTexture(MangudaiKind kind, boolean outer) {
		return switch (kind) {
			case CROSSBOW -> "wolfarmor:entity/wolf/mangudai/pillager_baby";
			case SPEAR -> "wolfarmor:entity/wolf/mangudai/goblin";
			case TRIDENT -> outer ? "minecraft:entity/zombie/drowned_outer_layer_baby" : "minecraft:entity/zombie/drowned_baby";
			default -> "wolfarmor:entity/wolf/mangudai/skeleton_baby";
		};
	}

	/**
	 * The item model of the rider of a kind for a client without the mod. It has the boxes of RiderBoxes in the frame of
	 * the entity model, as the chest packs do. The legs are fixed in the sitting pose. The outer layer is the second model
	 * of the drowned.
	 */
	static JsonObject riderModel(MangudaiKind kind, boolean outer) {
		java.util.List<BoxModel.Box> boxes = new java.util.ArrayList<>();
		for (RiderBoxes.Part part : RiderBoxes.rigParts(kind, outer)) {
			for (RiderBoxes.Box box : part.boxes()) {
				boxes.add(new BoxModel.Box(box.texU(), box.texV(), part.pivotX() + box.x(), part.pivotY() + box.y(),
					part.pivotZ() + box.z(), box.width(), box.height(), box.depth(), box.grow(), box.turned(), box.backface()));
			}
		}
		return BoxModel.model(riderTexture(kind, outer), RiderBoxes.TEXTURE_SIZE, RiderBoxes.TEXTURE_SIZE,
			boxes.toArray(BoxModel.Box[]::new));
	}

	/** The item definition of the rider of a kind. The drowned has its outer layer as a second model. */
	static JsonObject riderDefinition(MangudaiKind kind) {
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

	/** The atlas file of the items. It adds the entity textures of the riders as single sources. */
	static JsonObject itemAtlas() {
		return obj("sources", array(
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/skeleton_baby"),
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/pillager_baby"),
			obj("type", "minecraft:single", "resource", "wolfarmor:entity/wolf/mangudai/goblin"),
			obj("type", "minecraft:single", "resource", "minecraft:entity/zombie/drowned_baby"),
			obj("type", "minecraft:single", "resource", "minecraft:entity/zombie/drowned_outer_layer_baby")));
	}

	/** An item definition that draws one model. */
	static JsonObject definition(String model) {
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

	/** The modified level that the enchanting table gives to a slot, for an item of enchantability 1, at the extremes. */
	public static int[] modifiedRange(int slotLevel) {
		// The table adds 1 and 0 random parts for enchantability 1, then scales by 0.85 to 1.15.
		double base = slotLevel + 1;
		return new int[] {(int) Math.round(base * 0.85D), (int) Math.round(base * 1.15D)};
	}

	/** The highest level of the middle slot of a table with 15 shelves. The base is at most 8 + 7 + 15 = 30. */
	public static int middleSlotMax() {
		return 30 * 2 / 3 + 1;
	}

	/** The level of the top slot of a table with 15 shelves. */
	public static int topSlot() {
		return 30;
	}
}
