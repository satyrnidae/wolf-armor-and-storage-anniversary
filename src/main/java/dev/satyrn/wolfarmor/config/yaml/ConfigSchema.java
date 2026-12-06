// The options of one config class, read by reflection. The schema stores the key, the field, the default value and the
// comment of each option. The comment comes from the comment resource that the processor writes from the Javadoc.
// If the resource has no text for a field, the comment comes from the YamlComment annotation.
package dev.satyrn.wolfarmor.config.yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

public final class ConfigSchema {
	/** The folder of the comment resources. The name of a resource is the binary class name plus {@code .properties}. */
	public static final String COMMENT_DIR = "META-INF/wolfarmor/comments/";

	private static final Map<Class<?>, ConfigSchema> CACHE = new ConcurrentHashMap<>();

	private final Class<?> type;
	private final String fileName;
	private final String section;
	private final String comment;
	private final List<Option> options;

	private ConfigSchema(Class<?> type, String fileName, String section, String comment, List<Option> options) {
		this.type = type;
		this.fileName = fileName;
		this.section = section;
		this.comment = comment;
		this.options = options;
	}

	/** One option of a config class. */
	public record Option(String key, Field field, Class<?> type, Object defaultValue, String comment) {
		public Object get() {
			try {
				return field.get(null);
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		}

		public void set(Object value) {
			try {
				field.set(null, value);
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		}

		/** Converts the text of an edit box to the type of the option. An invalid text throws IllegalArgumentException. */
		public Object parse(String text) {
			String trimmed = text.strip();
			if (type == boolean.class) {
				if (trimmed.equalsIgnoreCase("true") || trimmed.equalsIgnoreCase("false")) {
					return Boolean.parseBoolean(trimmed);
				}
				throw new IllegalArgumentException("Not a boolean: " + text);
			}
			if (type == int.class) {
				return Integer.parseInt(trimmed);
			}
			if (type == long.class) {
				return Long.parseLong(trimmed);
			}
			if (type == double.class) {
				return Double.parseDouble(trimmed);
			}
			if (type == String.class) {
				return text;
			}
			for (Object constant : type.getEnumConstants()) {
				if (((Enum<?>) constant).name().equalsIgnoreCase(trimmed)) {
					return constant;
				}
			}
			throw new IllegalArgumentException("Not a value of " + type.getSimpleName() + ": " + text);
		}

		/** The text of a value as the file writes it. */
		public String display(Object value) {
			return value instanceof Enum<?> constant ? constant.name().toLowerCase(java.util.Locale.ROOT)
				: String.valueOf(value);
		}
	}

	public static ConfigSchema of(Class<?> type) {
		return CACHE.computeIfAbsent(type, ConfigSchema::read);
	}

	public Class<?> type() {
		return type;
	}

	/** The file name without the extension. */
	public String fileName() {
		return fileName;
	}

	/** The key of the section in the file. An empty text means the options are at the top level of the file. */
	public String section() {
		return section;
	}

	/** The comment above the section key. */
	public String comment() {
		return comment;
	}

	public List<Option> options() {
		return options;
	}

	/** Converts a field name to a key. {@code autoEat} becomes {@code auto_eat}. */
	static String snakeCase(String name) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (Character.isUpperCase(c)) {
				if (i > 0) {
					out.append('_');
				}
				out.append(Character.toLowerCase(c));
			} else {
				out.append(c);
			}
		}
		return out.toString();
	}

	private static ConfigSchema read(Class<?> type) {
		ConfigFile file = type.getAnnotation(ConfigFile.class);
		if (file == null) {
			throw new IllegalArgumentException(type.getName() + " has no ConfigFile annotation.");
		}
		Properties comments = comments(type);
		List<Option> options = new ArrayList<>();
		for (Field field : type.getDeclaredFields()) {
			ConfigOption option = field.getAnnotation(ConfigOption.class);
			if (option == null) {
				continue;
			}
			int modifiers = field.getModifiers();
			if (!Modifier.isPublic(modifiers) || !Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) {
				throw new IllegalArgumentException(field + " must be public, static and not final.");
			}
			Class<?> fieldType = field.getType();
			if (!supported(fieldType)) {
				throw new IllegalArgumentException(field + " has a type that is not supported.");
			}
			field.setAccessible(true);
			String key = option.key().isEmpty() ? snakeCase(field.getName()) : option.key();
			String comment = comments.getProperty(field.getName());
			if (comment == null) {
				YamlComment fallback = field.getAnnotation(YamlComment.class);
				comment = fallback == null ? "" : fallback.value();
			}
			options.add(new Option(key, field, fieldType, fieldValue(field), comment));
		}
		return new ConfigSchema(type, file.name(), file.section(), file.comment(), List.copyOf(options));
	}

	private static Object fieldValue(Field field) {
		try {
			return field.get(null);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean supported(Class<?> type) {
		return type == boolean.class || type == int.class || type == long.class || type == double.class
			|| type == String.class || type.isEnum();
	}

	private static Properties comments(Class<?> type) {
		Properties properties = new Properties();
		String resource = COMMENT_DIR + type.getName() + ".properties";
		try (InputStream stream = type.getClassLoader().getResourceAsStream(resource)) {
			if (stream != null) {
				try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
					properties.load(reader);
				}
			}
		} catch (IOException e) {
			// A resource that cannot be read is the same as a resource that is missing. The annotation applies.
		}
		return properties;
	}
}
