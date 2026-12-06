// Writes the text of a config file. The comment of each option goes above its key. The emitter writes the comment text
// by itself, so no comment can end at the wrong key.
package dev.satyrn.wolfarmor.config.yaml;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.snakeyaml.engine.v2.api.Dump;
import org.snakeyaml.engine.v2.api.DumpSettings;
import org.snakeyaml.engine.v2.common.FlowStyle;

final class YamlEmitter {
	/** The longest line of a comment, with the comment mark. */
	static final int WIDTH = 120;

	/** The indent of the options in a section. */
	static final String INDENT = "  ";

	static final String HEADER = "The mod writes the comments in this file. The mod replaces them when it saves the file.";
	static final String UNKNOWN = "Not a known option. Kept as it is.";

	private static final DumpSettings SETTINGS = DumpSettings.builder()
		.setDefaultFlowStyle(FlowStyle.BLOCK)
		.setWidth(Integer.MAX_VALUE)
		.build();

	private YamlEmitter() {
	}

	/**
	 * Writes the file text. A schema with no section writes its options at the top level. Another schema writes them
	 * under its section key. The top level unknown keys come last.
	 */
	static String emit(List<ConfigSchema> schemas, Map<String, Object> unknown,
		Map<String, Map<String, Object>> sectionUnknown) {
		StringBuilder out = new StringBuilder(comment(HEADER)).append('\n');
		for (ConfigSchema schema : schemas) {
			if (schema.section().isEmpty()) {
				options(out, schema, "");
			}
		}
		for (ConfigSchema schema : schemas) {
			if (schema.section().isEmpty()) {
				continue;
			}
			if (!schema.comment().isBlank()) {
				out.append(comment(schema.comment(), ""));
			}
			out.append(schema.section()).append(":\n");
			options(out, schema, INDENT);
			Map<String, Object> extra = sectionUnknown.getOrDefault(schema.section(), Map.of());
			if (!extra.isEmpty()) {
				unknown(out, extra, INDENT);
				out.append('\n');
			}
		}
		if (!unknown.isEmpty()) {
			unknown(out, unknown, "");
			out.append('\n');
		}
		return out.toString();
	}

	private static void options(StringBuilder out, ConfigSchema schema, String indent) {
		for (ConfigSchema.Option option : schema.options()) {
			if (!option.comment().isBlank()) {
				out.append(comment(option.comment(), indent));
			}
			out.append(indent(entry(option.key(), value(option)), indent)).append('\n');
		}
	}

	private static void unknown(StringBuilder out, Map<String, Object> extra, String indent) {
		out.append(comment(UNKNOWN, indent));
		for (Map.Entry<String, Object> entry : extra.entrySet()) {
			out.append(indent(entry(entry.getKey(), entry.getValue()), indent));
		}
	}

	/** Puts the indent before each line of a text that ends with a line break. */
	private static String indent(String text, String indent) {
		if (indent.isEmpty()) {
			return text;
		}
		StringBuilder out = new StringBuilder();
		for (String line : text.split("\n", -1)) {
			if (!line.isEmpty()) {
				out.append(indent).append(line).append('\n');
			}
		}
		return out.toString();
	}

	static String comment(String text) {
		return comment(text, "");
	}

	/** Returns the comment lines for a text. A blank line in the text becomes an empty comment line. */
	static String comment(String text, String indent) {
		StringBuilder out = new StringBuilder();
		for (String line : text.strip().split("\n", -1)) {
			if (line.isBlank()) {
				out.append(indent).append("#\n");
				continue;
			}
			StringBuilder current = new StringBuilder();
			for (String word : line.trim().split("\\s+")) {
				if (current.length() > 0 && indent.length() + 2 + current.length() + 1 + word.length() > WIDTH) {
					out.append(indent).append("# ").append(current).append('\n');
					current.setLength(0);
				}
				if (current.length() > 0) {
					current.append(' ');
				}
				current.append(word);
			}
			out.append(indent).append("# ").append(current).append('\n');
		}
		return out.toString();
	}

	/** An enum is written as its lower case name. The other types are written as they are. */
	private static Object value(ConfigSchema.Option option) {
		Object value = option.get();
		return value instanceof Enum<?> constant ? constant.name().toLowerCase(Locale.ROOT) : value;
	}

	/** Returns {@code key: value} and a line break. The YAML library writes the quoting and the nested values. */
	static String entry(String key, Object value) {
		if (value instanceof Double number) {
			if (number.isNaN()) {
				return key + ": .nan\n";
			}
			if (number.isInfinite()) {
				return key + (number > 0 ? ": .inf\n" : ": -.inf\n");
			}
		}
		Map<String, Object> single = new LinkedHashMap<>();
		single.put(key, value);
		// A Dump holds state while it writes, so each call uses its own.
		return new Dump(SETTINGS).dumpToString(single);
	}
}
