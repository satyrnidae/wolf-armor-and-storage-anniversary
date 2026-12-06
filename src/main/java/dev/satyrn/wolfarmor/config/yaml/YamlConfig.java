// Reads and writes a YAML config file for classes with ConfigFile and ConfigOption annotations. The classes of one file
// have the same file name. Each class has its own section in the file. A read applies the values to the static fields.
// The code then writes the file again, so new options appear in an old file. The code writes only if the text changes.
// A file that is not valid stays as it is, and the fields keep their values.
package dev.satyrn.wolfarmor.config.yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

public final class YamlConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(YamlConfig.class);

	private YamlConfig() {
	}

	/** The keys that the file has but the classes do not know. The keys of a section are under the section. */
	private record Unknown(Map<String, Object> top, Map<String, Map<String, Object>> sections) {
	}

	/** The file of the config classes in a folder. All classes must have the same file name. */
	public static Path fileOf(Path directory, Class<?>... types) {
		return directory.resolve(schemasOf(types).get(0).fileName() + ".yaml");
	}

	/** Reads the file in the folder, applies the values to the fields and writes the file again. */
	public static void load(Path directory, Class<?>... types) {
		List<ConfigSchema> schemas = schemasOf(types);
		Path file = fileOf(directory, types);
		Unknown unknown = new Unknown(new LinkedHashMap<>(), new LinkedHashMap<>());
		if (Files.exists(file)) {
			try {
				Map<String, Object> root = parse(Files.readString(file));
				apply(schemas, root);
				unknown = unknownOf(schemas, root);
			} catch (IOException | RuntimeException e) {
				// The file stays as it is, so the admin can fix it. A write would replace it with the defaults.
				LOGGER.warn("The file {} is not valid. The values in the file do not apply.", file, e);
				return;
			}
			for (String key : unknown.top().keySet()) {
				LOGGER.warn("The file {} has the key {}. The mod has no such option.", file, key);
			}
			unknown.sections().forEach((section, keys) -> keys.keySet().forEach(key ->
				LOGGER.warn("The file {} has the key {} in the section {}. The mod has no such option.", file, key,
					section)));
		}
		write(schemas, file, unknown);
	}

	/**
	 * Writes the values of the fields to the file. Keys that the mod does not know stay in the file. Returns false if
	 * the file was not written.
	 */
	public static boolean save(Path directory, Class<?>... types) {
		List<ConfigSchema> schemas = schemasOf(types);
		Path file = fileOf(directory, types);
		Unknown unknown = new Unknown(new LinkedHashMap<>(), new LinkedHashMap<>());
		if (Files.exists(file)) {
			try {
				unknown = unknownOf(schemas, parse(Files.readString(file)));
			} catch (IOException | RuntimeException e) {
				LOGGER.warn("The file {} is not valid. The save replaces it.", file, e);
			}
		}
		return write(schemas, file, unknown);
	}

	private static List<ConfigSchema> schemasOf(Class<?>... types) {
		if (types.length == 0) {
			throw new IllegalArgumentException("A config file needs at least 1 class.");
		}
		List<ConfigSchema> schemas = new ArrayList<>();
		Set<String> sections = new HashSet<>();
		for (Class<?> type : types) {
			ConfigSchema schema = ConfigSchema.of(type);
			if (!schema.fileName().equals(ConfigSchema.of(types[0]).fileName())) {
				throw new IllegalArgumentException(type.getName() + " is not in the file " + schema.fileName() + ".");
			}
			if (!sections.add(schema.section())) {
				throw new IllegalArgumentException("The file has the section \"" + schema.section() + "\" twice.");
			}
			schemas.add(schema);
		}
		return schemas;
	}

	private static Map<String, Object> parse(String text) {
		Object root = new Load(LoadSettings.builder().build()).loadFromString(text);
		return stringMap(root, "The top level of the file");
	}

	/** Returns the entries of a map. A missing value is an empty map. Any other value is an error. */
	private static Map<String, Object> stringMap(Object node, String name) {
		Map<String, Object> values = new LinkedHashMap<>();
		if (node == null) {
			return values;
		}
		if (!(node instanceof Map<?, ?> map)) {
			throw new IllegalArgumentException(name + " is not a map.");
		}
		for (Map.Entry<?, ?> entry : map.entrySet()) {
			if (!(entry.getKey() instanceof String key)) {
				throw new IllegalArgumentException("The key " + entry.getKey() + " is not a string.");
			}
			values.put(key, entry.getValue());
		}
		return values;
	}

	/** The values that belong to a schema. They are the top level of the file or the map of the section. */
	private static Map<String, Object> valuesOf(ConfigSchema schema, Map<String, Object> root) {
		return schema.section().isEmpty() ? root
			: stringMap(root.get(schema.section()), "The section " + schema.section());
	}

	/** Converts all values before it sets a field, so an error in 1 value leaves all fields as they are. */
	private static void apply(List<ConfigSchema> schemas, Map<String, Object> root) {
		Map<ConfigSchema.Option, Object> converted = new LinkedHashMap<>();
		for (ConfigSchema schema : schemas) {
			Map<String, Object> values = valuesOf(schema, root);
			for (ConfigSchema.Option option : schema.options()) {
				if (values.containsKey(option.key())) {
					converted.put(option, convert(option, values.get(option.key())));
				}
			}
		}
		converted.forEach(ConfigSchema.Option::set);
	}

	private static Unknown unknownOf(List<ConfigSchema> schemas, Map<String, Object> root) {
		Set<String> known = new HashSet<>();
		Map<String, Map<String, Object>> sections = new LinkedHashMap<>();
		for (ConfigSchema schema : schemas) {
			Set<String> keys = new HashSet<>();
			schema.options().forEach(option -> keys.add(option.key()));
			if (schema.section().isEmpty()) {
				known.addAll(keys);
				continue;
			}
			known.add(schema.section());
			Map<String, Object> extra = new LinkedHashMap<>(valuesOf(schema, root));
			extra.keySet().removeAll(keys);
			if (!extra.isEmpty()) {
				sections.put(schema.section(), extra);
			}
		}
		Map<String, Object> top = new LinkedHashMap<>(root);
		top.keySet().removeAll(known);
		return new Unknown(top, sections);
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
	private static boolean write(List<ConfigSchema> schemas, Path file, Unknown unknown) {
		String text = YamlEmitter.emit(schemas, unknown.top(), unknown.sections());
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
