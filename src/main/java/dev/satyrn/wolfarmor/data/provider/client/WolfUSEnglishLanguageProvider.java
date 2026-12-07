// Writes the en_us lang file. The config screen shows the key and the Javadoc of an option, so an option label and a
// tooltip are optional.
package dev.satyrn.wolfarmor.data.provider.client;

import static dev.satyrn.wolfarmor.data.WolfTiers.obj;

import dev.satyrn.wolfarmor.data.provider.JsonProvider;
import net.minecraft.data.PackOutput;

public final class WolfUSEnglishLanguageProvider extends JsonProvider {
	public WolfUSEnglishLanguageProvider(PackOutput output) {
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
				"wolfarmor.config.option.ender_chests", "Ender Chests"));
	}
}
