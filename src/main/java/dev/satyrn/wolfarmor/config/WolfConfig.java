// Server options of the mod, read from config/wolfarmor.json. If the file is missing, the mod writes it with the
// default values. The mod writes it again after each read, so new options appear in an old file.
package dev.satyrn.wolfarmor.config;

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

public final class WolfConfig {
	/** Tamed wolves have hunger. The name of a wolf for a client without the mod shows the hunger. */
	public static boolean hunger = true;
	/** A wolf with a chest eats food from the chest when it is hurt or hungry. */
	public static boolean autoEat = true;
	/** A starving wolf can die. If false, starvation stops at 4 hearts. */
	public static boolean starvation = false;

	/** The name of a wolf for a player without the mod shows the hearts of the wolf. */
	public static boolean showHealth = true;

	/** Wild wolves howl on full moon nights. */
	public static boolean howl = true;

	/** A player without the mod sees the items of a wolf on display entities. This needs the resource pack of the mod. */
	public static boolean displayEntities = true;

	/** A wolf with a Mangudai item gets a rider that shoots at its target. */
	public static boolean mangudai = true;

	/** A tamed adult wolf has a personality that changes its fights. If false, every wolf is normal. */
	public static boolean personalities = true;

	/** A wolf accepts an ender chest. A wolf that already has one keeps it if this is false. */
	public static boolean enderChests = true;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private WolfConfig() {
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("wolfarmor.json");
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
				// The code reads all options before it applies one, so an error leaves the defaults whole.
				boolean newHunger = bool(json, "hunger", hunger);
				boolean newAutoEat = bool(json, "auto_eat", autoEat);
				boolean newStarvation = bool(json, "starvation", starvation);
				boolean newShowHealth = bool(json, "show_health", showHealth);
				boolean newHowl = bool(json, "howl", howl);
				boolean newDisplayEntities = bool(json, "display_entities", displayEntities);
				boolean newMangudai = bool(json, "mangudai", mangudai);
				boolean newPersonalities = bool(json, "personalities", personalities);
				personalities = newPersonalities;
				boolean newEnderChests = bool(json, "ender_chests", enderChests);
				hunger = newHunger;
				autoEat = newAutoEat;
				starvation = newStarvation;
				showHealth = newShowHealth;
				howl = newHowl;
				displayEntities = newDisplayEntities;
				mangudai = newMangudai;
				enderChests = newEnderChests;
			} catch (IOException | RuntimeException e) {
				// The file stays as it is, so the admin can fix it. The write below would replace it with defaults.
				WolfArmorMod.LOGGER.warn("The file {} is not valid. The default options apply.", path, e);
				return;
			}
		}
		JsonObject out = new JsonObject();
		out.addProperty("personalities", personalities);
		out.addProperty("hunger", hunger);
		out.addProperty("auto_eat", autoEat);
		out.addProperty("starvation", starvation);
		out.addProperty("show_health", showHealth);
		out.addProperty("howl", howl);
		out.addProperty("display_entities", displayEntities);
		out.addProperty("mangudai", mangudai);
		out.addProperty("ender_chests", enderChests);
		try (Writer writer = Files.newBufferedWriter(path)) {
			GSON.toJson(out, writer);
		} catch (IOException e) {
			WolfArmorMod.LOGGER.warn("The file {} was not written.", path, e);
		}
	}

	private static boolean bool(JsonObject json, String key, boolean fallback) {
		return json.has(key) ? json.get(key).getAsBoolean() : fallback;
	}
}
