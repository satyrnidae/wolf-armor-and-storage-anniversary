// Writes the advancements of the mod. ModAdvancements awards armor_up and wolf_pack, and their trigger is impossible.
// The recipe advancements have no display and unlock the wolf armor recipes in the recipe book.
package dev.satyrn.wolfarmor.data.provider.server;

import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import com.google.gson.JsonObject;
import dev.satyrn.wolfarmor.data.ArmorTiers.Tier;
import dev.satyrn.wolfarmor.data.ArmorTiers;
import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.data.PackOutput;

public final class WolfAdvancementProvider extends JsonProvider {
	public WolfAdvancementProvider(PackOutput output) {
		super(output, PackOutput.Target.DATA_PACK, "Wolf Armor advancements");
	}

	/**
	 * The recipe advancements by path, inside the advancement folder. The path follows the vanilla rule
	 * recipes/category/name. The smithing recipe is a vanilla recipe, so its file keeps the tier name.
	 */
	public static Map<String, JsonObject> recipeAdvancements() {
		Map<String, JsonObject> files = new LinkedHashMap<>();
		for (Tier tier : ArmorTiers.TIERS) {
			if (tier.craft() != null) {
				files.put("recipes/equipment/" + tier.item(), ArmorTiers.recipeAdvancement(tier));
			}
		}
		files.put("recipes/equipment/" + ArmorTiers.tier("netherite").item(), ArmorTiers.smithingAdvancement());
		return files;
	}

	@Override
	protected void generate(Sink sink) {
		// Recipe advancements. They have no display, so a vanilla client sees only the recipe in its recipe book.
		recipeAdvancements().forEach((path, json) -> sink.save("advancement", "wolfarmor", path, json));
		sink.save("advancement", "wolfarmor", "armor_up",
			advancement("minecraft:wolf_armor", "Armor Up!", "Equip a wolf with armor", "wolf_equipped"));
		sink.save("advancement", "wolfarmor", "wolf_pack",
			advancement("minecraft:chest", "Wolf Pack", "Give a wolf some inventory space", "wolf_backpack"));
	}

	private static JsonObject advancement(String icon, String title, String description, String criterion) {
		return obj("display", obj("icon", obj("id", icon), "title", obj("text", title),
				"description", obj("text", description), "frame", "task", "show_toast", true, "announce_to_chat", true),
			"parent", "minecraft:husbandry/tame_an_animal",
			"criteria", obj(criterion, obj("trigger", "minecraft:impossible")));
	}
}
