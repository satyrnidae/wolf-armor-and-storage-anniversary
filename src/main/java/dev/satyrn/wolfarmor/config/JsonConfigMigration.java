// Moves the options of an old JSON config file to the YAML file. The code runs only if the JSON file exists and the
// YAML file does not. A JSON file that is not valid stays where it is, and the defaults apply. Delete this class in a
// later release, when no old JSON files remain.
package dev.satyrn.wolfarmor.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.satyrn.wolfarmor.config.yaml.ConfigSchema;
import dev.satyrn.wolfarmor.config.yaml.YamlConfig;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JsonConfigMigration {
	private static final Logger LOGGER = LoggerFactory.getLogger(JsonConfigMigration.class);

	private JsonConfigMigration() {
	}

	/** An old JSON file and the config class that takes its options. */
	public record Source(Class<?> type, String jsonName) {
	}

	/**
	 * Reads each {@code <jsonName>.json} in the folder, applies the values to the fields, writes the 1 YAML file and
	 * renames each JSON file that it read to {@code .json.bak}. The YAML file must not exist.
	 */
	public static void migrate(Path directory, Source... sources) {
		Class<?>[] types = Arrays.stream(sources).map(Source::type).distinct().toArray(Class<?>[]::new);
		if (Files.exists(YamlConfig.fileOf(directory, types))) {
			return;
		}
		List<Path> migrated = new ArrayList<>();
		for (Source source : sources) {
			Path json = directory.resolve(source.jsonName() + ".json");
			if (Files.exists(json) && read(source.type(), json)) {
				migrated.add(json);
			}
		}
		if (migrated.isEmpty()) {
			return;
		}
		if (!YamlConfig.save(directory, types)) {
			// The JSON files stay where they are, so the options are not lost. The next start tries again.
			return;
		}
		for (Path json : migrated) {
			String name = json.getFileName().toString();
			try {
				Files.move(json, directory.resolve(name + ".bak"), StandardCopyOption.REPLACE_EXISTING);
				LOGGER.info("The options of {} moved to {}.", name, YamlConfig.fileOf(directory, types).getFileName());
			} catch (IOException e) {
				LOGGER.warn("The file {} was not renamed.", json, e);
			}
		}
	}

	/** Applies the values of a JSON file to the fields. Returns false if the file is not valid. */
	private static boolean read(Class<?> type, Path json) {
		ConfigSchema schema = ConfigSchema.of(type);
		try (Reader reader = Files.newBufferedReader(json)) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			// The code converts all options before it applies one, so an error leaves the defaults whole.
			Map<ConfigSchema.Option, Object> converted = new LinkedHashMap<>();
			for (ConfigSchema.Option option : schema.options()) {
				if (root.has(option.key())) {
					converted.put(option, convert(option, root.get(option.key())));
				}
			}
			converted.forEach(ConfigSchema.Option::set);
			return true;
		} catch (IOException | RuntimeException e) {
			// The file stays as it is, so the admin can fix it. The default options apply.
			LOGGER.warn("The file {} is not valid. The default options apply.", json, e);
			return false;
		}
	}

	private static Object convert(ConfigSchema.Option option, JsonElement element) {
		Class<?> type = option.type();
		if (!element.isJsonPrimitive()) {
			throw new IllegalArgumentException("The value of " + option.key() + " is not a single value.");
		}
		if (type == boolean.class) {
			return element.getAsBoolean();
		}
		if (type == int.class) {
			return element.getAsInt();
		}
		if (type == long.class) {
			return element.getAsLong();
		}
		if (type == double.class) {
			return element.getAsDouble();
		}
		if (type == String.class) {
			return element.getAsString();
		}
		String name = element.getAsString();
		for (Object constant : type.getEnumConstants()) {
			if (((Enum<?>) constant).name().equalsIgnoreCase(name)) {
				return constant;
			}
		}
		throw new IllegalArgumentException("The value " + name + " is not valid for " + option.key() + ".");
	}
}
