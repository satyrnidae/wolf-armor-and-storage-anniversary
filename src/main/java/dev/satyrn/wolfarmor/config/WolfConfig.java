// Server options of the mod, read from config/wolfarmor.yaml. If the file is missing, the mod writes it with the
// default values. The mod writes it again after each read, so new options appear in an old file. The comment of each
// option in the file is the Javadoc of its field. An old wolfarmor.json moves to the YAML file once.
package dev.satyrn.wolfarmor.config;

import dev.satyrn.wolfarmor.config.yaml.ConfigFile;
import dev.satyrn.wolfarmor.config.yaml.ConfigOption;
import dev.satyrn.wolfarmor.config.yaml.YamlConfig;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

@ConfigFile(name = "wolfarmor")
public final class WolfConfig {
	/** Tamed wolves have hunger. The name of a wolf for a client without the mod shows the hunger. */
	@ConfigOption
	public static boolean hunger = true;
	/** A wolf with a chest eats food from the chest when it is hurt or hungry. */
	@ConfigOption
	public static boolean autoEat = true;
	/** A starving wolf can die. If false, starvation stops at 4 hearts. */
	@ConfigOption
	public static boolean starvation = false;

	/** The name of a wolf for a player without the mod shows the hearts of the wolf. */
	@ConfigOption
	public static boolean showHealth = true;

	/** Wild wolves howl on full moon nights. */
	@ConfigOption
	public static boolean howl = true;

	/** A player without the mod sees the items of a wolf on display entities. This needs the resource pack of the mod. */
	@ConfigOption
	public static boolean displayEntities = true;

	/** A wolf with a Mangudai item gets a rider that shoots at its target. */
	@ConfigOption
	public static boolean mangudai = true;

	/** A wolf accepts an ender chest. A wolf that already has one keeps it if this is false. */
	@ConfigOption
	public static boolean enderChests = true;

	private WolfConfig() {
	}

	public static void load() {
		Path directory = FabricLoader.getInstance().getConfigDir();
		JsonConfigMigration.migrate(WolfConfig.class, directory, "wolfarmor");
		YamlConfig.load(WolfConfig.class, directory);
	}
}
