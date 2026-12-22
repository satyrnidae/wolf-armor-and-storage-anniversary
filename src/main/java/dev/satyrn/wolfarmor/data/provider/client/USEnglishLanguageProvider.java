// Writes the en_us lang file. The config screen shows the key and the Javadoc of an option, so an option label and a
// tooltip are optional.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.ArmorTiers.obj;

import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class USEnglishLanguageProvider extends JsonProvider {
	public USEnglishLanguageProvider(PackOutput output) {
		super(output, PackOutput.Target.RESOURCE_PACK, "Wolf Armor en_us language");
	}

	@Override
	protected void generate(Sink sink) {
		sink.save("lang", "wolfarmor", "en_us",
			obj("subtitles.wolfarmor.wolf_howl", "Wolf howls", "enchantment.wolfarmor.mangudai", "Mangudai",
				"wolfarmor.personality.timid", "Timid", "wolfarmor.personality.cautious", "Cautious",
				"wolfarmor.personality.normal", "Normal", "wolfarmor.personality.gallant", "Gallant",
				"wolfarmor.personality.aggressive", "Aggressive",
				"wolfarmor.config.title", "Wolf Armor and Storage - Anniversary Edition",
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
				"wolfarmor.config.option.ender_chests", "Ender Chests",
				"wolfarmor.config.option.copper_chests", "Copper Chests",
				"wolfarmor.config.option.golem_pickup", "Golem Pickup",
				"tag.item.wolfarmor.enchantable.mangudai", "Mangudai Enchantable",
				"tag.item.wolfarmor.offhand_projectiles", "Wolf Off Hand Ammo",
				"tag.item.wolfarmor.equipment.armor", "Wolf Armor",
				"tag.item.wolfarmor.equipment.charms", "Wolf Charms",
				"tag.item.wolfarmor.equipment.chest", "Wolf Chests",
				"tag.item.wolfarmor.equipment.main_hand", "Wolf Main Hand Items",
				"tag.item.wolfarmor.equipment.off_hand", "Wolf Off Hand Items",
				"tag.item.wolfarmor.equipment.held.as_spear", "Held as Spear",
				"tag.item.wolfarmor.equipment.held.as_sword", "Held as Sword",
				"tag.item.wolfarmor.equipment.held.as_trident", "Held as Trident",
				"tag.item.wolfarmor.equipment.held.by_handle", "Held by Handle",
				"tag.item.wolfarmor.equipment.on_back.angle_offset_slung", "Slung at an Angle on Back",
				"tag.item.wolfarmor.equipment.on_back.hung_from_side", "Hung from Side on Back",
				"tag.item.wolfarmor.equipment.on_back.polearm", "Polearms on Back",
				"tag.item.wolfarmor.equipment.on_back.shield", "Shields on Back",
				"tag.item.wolfarmor.equipment.on_back.slung", "Slung on Back"));
	}
}
