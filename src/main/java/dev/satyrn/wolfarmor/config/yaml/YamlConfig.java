// Reads and writes a YAML config file for a class with ConfigFile and ConfigOption annotations. A read applies the
// values to the static fields. The code then writes the file again, so new options appear in an old file. The code
// writes only if the text changes. A file that is not valid stays as it is, and the fields keep their values.
package dev.satyrn.wolfarmor.config.yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

public final class YamlConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(YamlConfig.class);

	private YamlConfig() {
	}

	/** The file of a config class in a folder. */
	public static Path fileOf(Class<?> type, Path directory) {
		return directory.resolve(ConfigSchema.of(type).fileName() + ".yaml");
	}

	/** Reads the file in the folder, applies the values to the fields and writes the file again. */
	public static void load(Class<?> type, Path directory) {
		ConfigSchema schema = ConfigSchema.of(type);
		Path file = fileOf(type, directory);
		Map<String, Object> unknown = new LinkedHashMap<>();
		if (Files.exists(file)) {
			try {
				apply(schema, parse(Files.readString(file)), unknown);
			} catch (IOException | RuntimeException e) {
				// The file stays as it is, so the admin can fix it. A write would replace it with the defaults.
				LOGGER.warn("The file {} is not valid. The values in the file do not apply.", file, e);
				return;
			}
			for (String key : unknown.keySet()) {
				LOGGER.warn("The file {} has the key {}. The mod has no such option.", file, key);
			}
		}
		write(schema, file, unknown);
	}

	/**
	 * Writes the values of the fields to the file. Keys that the mod does not know stay in the file. Returns false if
	 * the file was not written.
	 */
	public static boolean save(Class<?> type, Path directory) {
		ConfigSchema schema = ConfigSchema.of(type);
		Path file = fileOf(type, directory);
		Map<String, Object> unknown = new LinkedHashMap<>();
		if (Files.exists(file)) {
			try {
				Map<String, Object> values = parse(Files.readString(file));
				for (Map.Entry<String, Object> entry : values.entrySet()) {
					if (schema.options().stream().noneMatch(option -> option.key().equals(entry.getKey()))) {
						unknown.put(entry.getKey(), entry.getValue());
					}
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.warn("The file {} is not valid. The save replaces it.", file, e);
			}
		}
		return write(schema, file, unknown);
	}

	private static Map<String, Object> parse(String text) {
		Object root = new Load(LoadSettings.builder().build()).loadFromString(text);
		Map<String, Object> values = new LinkedHashMap<>();
		if (root == null) {
			return values;
		}
		if (!(root instanceof Map<?, ?> map)) {
			throw new IllegalArgumentException("The top level of the file is not a map.");
		}
		for (Map.Entry<?, ?> entry : map.entrySet()) {
			if (!(entry.getKey() instanceof String key)) {
				throw new IllegalArgumentException("The key " + entry.getKey() + " is not a string.");
			}
			values.put(key, entry.getValue());
		}
		return values;
	}

	/** Converts all values before it sets a field, so an error in 1 value leaves all fields as they are. */
	private static void apply(ConfigSchema schema, Map<String, Object> values, Map<String, Object> unknown) {
		Map<ConfigSchema.Option, Object> converted = new LinkedHashMap<>();
		for (ConfigSchema.Option option : schema.options()) {
			if (values.containsKey(option.key())) {
				converted.put(option, convert(option, values.get(option.key())));
			}
		}
		for (Map.Entry<String, Object> entry : values.entrySet()) {
			if (schema.options().stream().noneMatch(option -> option.key().equals(entry.getKey()))) {
				unknown.put(entry.getKey(), entry.getValue());
			}
		}
		converted.forEach(ConfigSchema.Option::set);
	}

	private static Object convert(ConfigSchema.Option option, Object raw) {
		Class<?> type = option.type();
		if (type == boolean.class && raw instanceof Boolean) {
			return raw;
		}
		if (type == int.class && (raw instanceof Integer || raw instanceof Long number && fitsInt(number))) {
			return ((Number) raw).intValue();
		}
		if (type == long.class && (raw instanceof Integer || raw instanceof Long)) {
			return ((Number) raw).longValue();
		}
		if (type == double.class && (raw instanceof Integer || raw instanceof Long || raw instanceof Double)) {
			return ((Number) raw).doubleValue();
		}
		if (type == String.class && raw instanceof String) {
			return raw;
		}
		if (type.isEnum() && raw instanceof String name) {
			for (Object constant : type.getEnumConstants()) {
				if (((Enum<?>) constant).name().equalsIgnoreCase(name)) {
					return constant;
				}
			}
		}
		throw new IllegalArgumentException("The value " + raw + " is not valid for the option " + option.key() + ".");
	}

	private static boolean fitsInt(long number) {
		return number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE;
	}

	/** Returns false if the file was not written. A file with the same text counts as written. */
	private static boolean write(ConfigSchema schema, Path file, Map<String, Object> unknown) {
		String text = YamlEmitter.emit(schema, unknown);
		try {
			// A file that an editor saved with CRLF line endings is the same file.
			if (Files.exists(file) && Files.readString(file).replace("\r\n", "\n").equals(text)) {
				return true;
			}
			Files.createDirectories(file.getParent());
			Files.writeString(file, text);
			return true;
		} catch (IOException e) {
			LOGGER.warn("The file {} was not written.", file, e);
			return false;
		}
	}
}
