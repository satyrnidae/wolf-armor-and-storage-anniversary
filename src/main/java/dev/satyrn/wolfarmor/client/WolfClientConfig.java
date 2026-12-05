// Client options of the mod, read from config/wolfarmor-client.yaml. If the file is missing, the mod writes it with the
// default values. The mod writes it again after each read, so new options appear in an old file. The comment of each
// option in the file is the Javadoc of its field. An old wolfarmor-client.json moves to the YAML file once.
package dev.satyrn.wolfarmor.client;

import dev.satyrn.wolfarmor.config.JsonConfigMigration;
import dev.satyrn.wolfarmor.config.yaml.ConfigFile;
import dev.satyrn.wolfarmor.config.yaml.ConfigOption;
import dev.satyrn.wolfarmor.config.yaml.YamlConfig;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

@ConfigFile(name = "wolfarmor-client")
public final class WolfClientConfig {
	/** Show the armor, health and food of a tamed wolf under its name tag while the player looks at it. */
	@ConfigOption
	public static boolean statusInNameplate = false;

	private WolfClientConfig() {
	}

	public static void load() {
		Path directory = FabricLoader.getInstance().getConfigDir();
		JsonConfigMigration.migrate(WolfClientConfig.class, directory, "wolfarmor-client");
		YamlConfig.load(WolfClientConfig.class, directory);
	}
}
