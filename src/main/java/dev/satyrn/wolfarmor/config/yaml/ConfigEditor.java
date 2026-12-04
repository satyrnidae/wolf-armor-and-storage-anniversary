// The pending edits of a config screen. An edit changes nothing until apply. A text that does not parse marks its
// option as not valid, and apply refuses to run. The class has no widget code, so a test can use it without a game.
package dev.satyrn.wolfarmor.config.yaml;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ConfigEditor {
	private final ConfigSchema schema;
	private final Map<ConfigSchema.Option, Object> pending = new HashMap<>();
	private final Set<ConfigSchema.Option> invalid = new HashSet<>();
	private final Map<ConfigSchema.Option, String> texts = new HashMap<>();

	public ConfigEditor(Class<?> type) {
		this.schema = ConfigSchema.of(type);
	}

	public ConfigSchema schema() {
		return schema;
	}

	/** The pending value of an option, or the value of its field if the option has no edit. */
	public Object get(ConfigSchema.Option option) {
		return pending.containsKey(option) ? pending.get(option) : option.get();
	}

	public void set(ConfigSchema.Option option, Object value) {
		pending.put(option, value);
		invalid.remove(option);
		texts.remove(option);
	}

	/** The text of an option for an edit box. It is the last text that the user typed, valid or not. */
	public String text(ConfigSchema.Option option) {
		String text = texts.get(option);
		return text != null ? text : option.display(get(option));
	}

	/** Parses the text and stores the value. Returns false and marks the option if the text is not valid. */
	public boolean setText(ConfigSchema.Option option, String text) {
		texts.put(option, text);
		try {
			set(option, option.parse(text));
			return true;
		} catch (IllegalArgumentException e) {
			invalid.add(option);
			return false;
		}
	}

	public boolean isValid(ConfigSchema.Option option) {
		return !invalid.contains(option);
	}

	/** True if no option has a text that does not parse. */
	public boolean valid() {
		return invalid.isEmpty();
	}

	/** True if a pending value differs from the value of its field. */
	public boolean changed() {
		return pending.entrySet().stream().anyMatch(entry -> !Objects.equals(entry.getValue(), entry.getKey().get()));
	}

	/** Sets the fields from the pending values and saves the file in the folder. */
	public void apply(Path directory) {
		if (!valid()) {
			throw new IllegalStateException("An option has a value that is not valid.");
		}
		pending.forEach(ConfigSchema.Option::set);
		pending.clear();
		texts.clear();
		YamlConfig.save(schema.type(), directory);
	}
}
