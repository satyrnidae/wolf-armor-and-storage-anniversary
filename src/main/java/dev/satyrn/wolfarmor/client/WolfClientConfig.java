// Client options of the mod, read from config/wolfarmor-client.json. If the file is missing, the mod writes it with the
// default values. The mod writes it again after each read, so new options appear in an old file.
package dev.satyrn.wolfarmor.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.satyrn.wolfarmor.WolfArmorMod;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class WolfClientConfig {
	/** Show the armor, health and food of a tamed wolf under its name tag while the player looks at it. */
	public static boolean statusInNameplate = false;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private WolfClientConfig() {
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("wolfarmor-client.json");
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				if (json.has("status_in_nameplate")) {
					statusInNameplate = json.get("status_in_nameplate").getAsBoolean();
				}
			} catch (IOException | RuntimeException e) {
				// The file stays as it is, so the user can fix it. The write below would replace it with defaults.
				WolfArmorMod.LOGGER.warn("The file {} is not valid. The default options apply.", path, e);
				return;
			}
		}
		JsonObject out = new JsonObject();
		out.addProperty("status_in_nameplate", statusInNameplate);
		try (Writer writer = Files.newBufferedWriter(path)) {
			GSON.toJson(out, writer);
		} catch (IOException e) {
			WolfArmorMod.LOGGER.warn("The file {} was not written.", path, e);
		}
	}
}
