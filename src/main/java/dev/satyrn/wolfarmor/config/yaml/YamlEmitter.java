// Writes the text of a config file. The comment of each option goes above its key. The emitter writes the comment text
// by itself, so no comment can end at the wrong key.
package dev.satyrn.wolfarmor.config.yaml;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.snakeyaml.engine.v2.api.Dump;
import org.snakeyaml.engine.v2.api.DumpSettings;
import org.snakeyaml.engine.v2.common.FlowStyle;

final class YamlEmitter {
	/** The longest line of a comment, with the comment mark. */
	static final int WIDTH = 120;

	static final String HEADER = "The mod writes the comments in this file. The mod replaces them when it saves the file.";
	static final String UNKNOWN = "Not a known option. Kept as it is.";

	private static final DumpSettings SETTINGS = DumpSettings.builder()
		.setDefaultFlowStyle(FlowStyle.BLOCK)
		.setWidth(Integer.MAX_VALUE)
		.build();

	private YamlEmitter() {
	}

	static String emit(ConfigSchema schema, Map<String, Object> unknown) {
		StringBuilder out = new StringBuilder(comment(HEADER)).append('\n');
		for (ConfigSchema.Option option : schema.options()) {
			if (!option.comment().isBlank()) {
				out.append(comment(option.comment()));
			}
			out.append(entry(option.key(), value(option))).append('\n');
		}
		if (!unknown.isEmpty()) {
			out.append(comment(UNKNOWN));
			for (Map.Entry<String, Object> extra : unknown.entrySet()) {
				out.append(entry(extra.getKey(), extra.getValue()));
			}
			out.append('\n');
		}
		return out.toString();
	}

	/** Returns the comment lines for a text. A blank line in the text becomes an empty comment line. */
	static String comment(String text) {
		StringBuilder out = new StringBuilder();
		for (String line : text.strip().split("\n", -1)) {
			if (line.isBlank()) {
				out.append("#\n");
				continue;
			}
			StringBuilder current = new StringBuilder();
			for (String word : line.trim().split("\\s+")) {
				if (current.length() > 0 && 2 + current.length() + 1 + word.length() > WIDTH) {
					out.append("# ").append(current).append('\n');
					current.setLength(0);
				}
				if (current.length() > 0) {
					current.append(' ');
				}
				current.append(word);
			}
			out.append("# ").append(current).append('\n');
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
