// The Mod Menu integration. It gives Mod Menu the config screen of the mod. No other class refers to Mod Menu. The
// entrypoint "modmenu" in fabric.mod.json loads this class only if Mod Menu is present.
package dev.satyrn.wolfarmor.compat.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.satyrn.wolfarmor.client.config.WolfConfigScreen;

public final class WolfArmorModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return WolfConfigScreen::new;
	}
}
