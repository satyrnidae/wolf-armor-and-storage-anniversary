// The pending edits of a config screen. An edit changes nothing until apply. A text that does not parse marks its
// option as not valid, and apply refuses to run. The class has no widget code, so a test can use it without a game.
package dev.satyrn.wolfarmor.config.yaml;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ConfigEditor {
	private final Class<?>[] types;
	private final List<ConfigSchema> schemas = new ArrayList<>();
	private final Map<ConfigSchema.Option, Object> pending = new HashMap<>();
	private final Set<ConfigSchema.Option> invalid = new HashSet<>();
	private final Map<ConfigSchema.Option, String> texts = new HashMap<>();

	/** An editor for the classes of 1 config file. */
	public ConfigEditor(Class<?>... types) {
		this.types = types.clone();
		for (Class<?> type : types) {
			this.schemas.add(ConfigSchema.of(type));
		}
	}

	/** The schemas of the file, in the order of the sections. */
	public List<ConfigSchema> schemas() {
		return List.copyOf(schemas);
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

	/**
	 * Sets the fields from the pending values and saves the file in the folder. The file has all sections. Returns false
	 * if the file was not written.
	 */
	public boolean apply(Path directory) {
		if (!valid()) {
			throw new IllegalStateException("An option has a value that is not valid.");
		}
		pending.forEach(ConfigSchema.Option::set);
		pending.clear();
		texts.clear();
		return YamlConfig.save(directory, types);
	}
}
