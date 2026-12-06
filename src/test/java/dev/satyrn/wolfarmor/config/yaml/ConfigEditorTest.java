package dev.satyrn.wolfarmor.config.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ConfigEditorTest {
	@ConfigFile(name = "editor")
	public static final class Sample {
		@ConfigOption
		@YamlComment("A flag.")
		public static boolean flag = true;

		@ConfigOption
		@YamlComment("A count.")
		public static int count = 5;

		@ConfigOption
		@YamlComment("A ratio.")
		public static double ratio = 0.5;

		@ConfigOption
		@YamlComment("A mode.")
		public static YamlConfigTest.Mode mode = YamlConfigTest.Mode.FAST;

		@ConfigOption
		@YamlComment("A label.")
		public static String label = "hello";
	}

	@TempDir
	Path dir;

	@BeforeEach
	void reset() {
		Sample.flag = true;
		Sample.count = 5;
		Sample.ratio = 0.5;
		Sample.mode = YamlConfigTest.Mode.FAST;
		Sample.label = "hello";
	}

	private static ConfigSchema.Option option(String key) {
		return ConfigSchema.of(Sample.class).options().stream().filter(o -> o.key().equals(key)).findFirst().orElseThrow();
	}

	@Test
	void parseConvertsTextToTheOptionType() {
		assertEquals(12, option("count").parse(" 12 "));
		assertEquals(0.25, option("ratio").parse("0.25"));
		assertEquals("any text", option("label").parse("any text"));
		assertEquals(YamlConfigTest.Mode.SLOW_DOWN, option("mode").parse("slow_down"));
		assertEquals(false, option("flag").parse("false"));
	}

	@Test
	void parseRejectsTextOfTheWrongType() {
		assertThrows(IllegalArgumentException.class, () -> option("count").parse("many"));
		assertThrows(IllegalArgumentException.class, () -> option("count").parse("1.5"));
		assertThrows(IllegalArgumentException.class, () -> option("ratio").parse(""));
		assertThrows(IllegalArgumentException.class, () -> option("mode").parse("none"));
		assertThrows(IllegalArgumentException.class, () -> option("flag").parse("maybe"));
	}

	@Test
	void editsStayPendingUntilApply() {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		editor.set(option("flag"), false);
		assertEquals(false, editor.get(option("flag")));
		assertTrue(Sample.flag, "the field does not change before apply");
		assertTrue(editor.changed());
	}

	@Test
	void unchangedEditorHasNoChange() {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		editor.set(option("flag"), true);
		assertFalse(editor.changed());
	}

	@Test
	void invalidTextBlocksApply() {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		assertFalse(editor.setText(option("count"), "many"));
		assertFalse(editor.isValid(option("count")));
		assertFalse(editor.valid());
		assertThrows(IllegalStateException.class, () -> editor.apply(dir));
		assertTrue(editor.setText(option("count"), "7"));
		assertTrue(editor.valid());
	}

	@Test
	void textKeepsWhatTheUserTyped() {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		assertEquals("5", editor.text(option("count")));
		editor.setText(option("count"), "many");
		assertEquals("many", editor.text(option("count")));
		editor.setText(option("count"), "8");
		assertEquals("8", editor.text(option("count")));
	}

	@Test
	void applySetsFieldsAndWritesTheFile() throws IOException {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		editor.set(option("flag"), false);
		editor.setText(option("count"), "9");
		editor.setText(option("mode"), "slow_down");
		editor.setText(option("label"), "changed");
		editor.apply(dir);
		assertFalse(Sample.flag);
		assertEquals(9, Sample.count);
		assertEquals(YamlConfigTest.Mode.SLOW_DOWN, Sample.mode);
		assertEquals("changed", Sample.label);
		String text = Files.readString(dir.resolve("editor.yaml"));
		assertTrue(text.contains("count: 9\n"), text);
		assertTrue(text.contains("flag: false\n"), text);
	}

	@Test
	void settingTheDefaultValueIsNoChange() {
		ConfigEditor editor = new ConfigEditor(Sample.class);
		assertEquals(5, option("count").defaultValue());
		editor.set(option("count"), 9);
		assertTrue(editor.changed());
		editor.set(option("count"), option("count").defaultValue());
		assertFalse(editor.changed());
	}

	@Test
	void applyReturnsFalseIfTheFileIsNotWritten() throws IOException {
		Path notADirectory = Files.createFile(dir.resolve("file"));
		assertFalse(new ConfigEditor(Sample.class).apply(notADirectory));
		assertTrue(new ConfigEditor(Sample.class).apply(dir));
	}

	@Test
	void displayShowsTheValueAsTheFileWritesIt() {
		assertEquals("slow_down", option("mode").display(YamlConfigTest.Mode.SLOW_DOWN));
		assertEquals("5", option("count").display(5));
		assertEquals("hello", option("label").display("hello"));
	}
}
