package dev.satyrn.wolfarmor.config.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class YamlConfigTest {
	public enum Mode {
		FAST, SLOW_DOWN
	}

	@ConfigFile(name = "sample")
	public static final class Sample {
		@ConfigOption
		@YamlComment("Ignored, because the comment resource has a text for this field.")
		public static boolean autoEat = true;

		@ConfigOption(key = "limit")
		@YamlComment("The largest count.")
		public static int maxCount = 5;

		@ConfigOption
		@YamlComment("A long value.")
		public static long big = 10L;

		@ConfigOption
		@YamlComment("A ratio.")
		public static double ratio = 0.5;

		@ConfigOption
		@YamlComment("A label.")
		public static String label = "hello";

		@ConfigOption
		@YamlComment("A mode.")
		public static Mode mode = Mode.FAST;
	}

	@TempDir
	Path dir;

	@BeforeEach
	void reset() {
		Sample.autoEat = true;
		Sample.maxCount = 5;
		Sample.big = 10L;
		Sample.ratio = 0.5;
		Sample.label = "hello";
		Sample.mode = Mode.FAST;
	}

	private Path file() {
		return dir.resolve("sample.yaml");
	}

	private String text() throws IOException {
		return Files.readString(file());
	}

	@Test
	void keyComesFromFieldNameOrAnnotation() {
		ConfigSchema schema = ConfigSchema.of(Sample.class);
		assertEquals("auto_eat", schema.options().get(0).key());
		assertEquals("limit", schema.options().get(1).key());
		assertEquals("big", schema.options().get(2).key());
	}

	@Test
	void resourceCommentWinsOverAnnotation() {
		ConfigSchema schema = ConfigSchema.of(Sample.class);
		assertEquals("Text from the comment resource.", schema.options().get(0).comment());
		assertEquals("The largest count.", schema.options().get(1).comment());
	}

	@Test
	void missingFileIsWrittenWithDefaultsAndComments() throws IOException {
		YamlConfig.load(dir, Sample.class);
		String text = text();
		assertTrue(text.contains("# Text from the comment resource.\nauto_eat: true\n"), text);
		assertTrue(text.contains("# The largest count.\nlimit: 5\n"), text);
		assertTrue(text.contains("mode: fast\n"), text);
		assertTrue(text.contains("label: hello\n"), text);
		assertTrue(text.contains("ratio: 0.5\n"), text);
	}

	@Test
	void commentWrapsAtOneHundredTwentyCharacters() throws IOException {
		StringBuilder word = new StringBuilder();
		for (int i = 0; i < 60; i++) {
			word.append("word ");
		}
		String wrapped = YamlEmitter.comment(word.toString().trim());
		for (String line : wrapped.split("\n")) {
			assertTrue(line.length() <= 120, line);
			assertTrue(line.startsWith("# "), line);
		}
		assertTrue(wrapped.split("\n").length > 1);
	}

	@Test
	void blankLineInCommentBecomesEmptyCommentLine() {
		assertEquals("# One.\n#\n# Two.\n", YamlEmitter.comment("One.\n\nTwo."));
	}

	@Test
	void valuesApplyToFields() throws IOException {
		Files.writeString(file(), """
				auto_eat: false
				limit: 9
				big: 5000000000
				ratio: 2
				label: "yes"
				mode: SLOW_down
				""");
		YamlConfig.load(dir, Sample.class);
		assertFalse(Sample.autoEat);
		assertEquals(9, Sample.maxCount);
		assertEquals(5_000_000_000L, Sample.big);
		assertEquals(2.0, Sample.ratio);
		assertEquals("yes", Sample.label);
		assertEquals(Mode.SLOW_DOWN, Sample.mode);
	}

	@Test
	void flowStyleIsAccepted() throws IOException {
		Files.writeString(file(), "{auto_eat: false, limit: 3}\n");
		YamlConfig.load(dir, Sample.class);
		assertFalse(Sample.autoEat);
		assertEquals(3, Sample.maxCount);
	}

	@Test
	void missingKeyKeepsDefault() throws IOException {
		Files.writeString(file(), "limit: 7\n");
		YamlConfig.load(dir, Sample.class);
		assertEquals(7, Sample.maxCount);
		assertTrue(Sample.autoEat);
		assertTrue(text().contains("auto_eat: true\n"), "the rewrite adds the missing option");
	}

	@Test
	void wrongTypeKeepsDefaultsAndTheFile() throws IOException {
		String broken = "auto_eat: false\nlimit: many\n";
		Files.writeString(file(), broken);
		YamlConfig.load(dir, Sample.class);
		assertTrue(Sample.autoEat, "no option applies if 1 option is wrong");
		assertEquals(5, Sample.maxCount);
		assertEquals(broken, text());
	}

	@Test
	void notValidYamlKeepsTheFile() throws IOException {
		String broken = "auto_eat: [unclosed\n";
		Files.writeString(file(), broken);
		YamlConfig.load(dir, Sample.class);
		assertEquals(broken, text());
	}

	@Test
	void unknownKeyIsKept() throws IOException {
		Files.writeString(file(), "limit: 7\nfuture_option: 12\n");
		YamlConfig.load(dir, Sample.class);
		String text = text();
		assertTrue(text.contains("future_option: 12\n"), text);
		assertTrue(text.indexOf("future_option") > text.indexOf("mode:"), "unknown keys follow the options");
	}

	@Test
	void unchangedFileIsNotWritten() throws IOException {
		YamlConfig.load(dir, Sample.class);
		FileTime old = FileTime.fromMillis(1_000_000_000L);
		Files.setLastModifiedTime(file(), old);
		YamlConfig.load(dir, Sample.class);
		assertEquals(old, Files.getLastModifiedTime(file()));
	}

	@Test
	void writtenFileReadsBackToTheSameValues() throws IOException {
		Sample.autoEat = false;
		Sample.maxCount = -4;
		Sample.big = Long.MIN_VALUE;
		Sample.ratio = 1.0e-7;
		Sample.mode = Mode.SLOW_DOWN;
		for (String label : new String[] {"yes", "123", "a: b", "", "# not a comment", "two\nlines", " pad ", "null"}) {
			Sample.label = label;
			YamlConfig.save(dir, Sample.class);
			reset();
			YamlConfig.load(dir, Sample.class);
			assertEquals(label, Sample.label);
			assertFalse(Sample.autoEat);
			assertEquals(-4, Sample.maxCount);
			assertEquals(Long.MIN_VALUE, Sample.big);
			assertEquals(1.0e-7, Sample.ratio);
			assertEquals(Mode.SLOW_DOWN, Sample.mode);
			Sample.autoEat = false;
			Sample.maxCount = -4;
			Sample.big = Long.MIN_VALUE;
			Sample.ratio = 1.0e-7;
			Sample.mode = Mode.SLOW_DOWN;
		}
	}

	@Test
	void saveReportsAFailedWrite() throws IOException {
		Path notADirectory = Files.writeString(dir.resolve("file"), "x");
		assertFalse(YamlConfig.save(notADirectory, Sample.class));
		assertTrue(YamlConfig.save(dir, Sample.class));
	}

	@Test
	void fileWithCrlfLineEndingsIsNotWritten() throws IOException {
		YamlConfig.load(dir, Sample.class);
		Files.writeString(file(), text().replace("\n", "\r\n"));
		FileTime old = FileTime.fromMillis(1_000_000_000L);
		Files.setLastModifiedTime(file(), old);
		YamlConfig.load(dir, Sample.class);
		assertEquals(old, Files.getLastModifiedTime(file()));
	}

	@Test
	void saveKeepsUnknownKeys() throws IOException {
		Files.writeString(file(), "limit: 7\nfuture_option: 12\n");
		Sample.maxCount = 8;
		YamlConfig.save(dir, Sample.class);
		String text = text();
		assertTrue(text.contains("limit: 8\n"), text);
		assertTrue(text.contains("future_option: 12\n"), text);
	}

	@ConfigFile(name = "sectioned", section = "common", comment = "The common options.")
	public static final class Common {
		@ConfigOption
		@YamlComment("A flag.")
		public static boolean flag = true;
	}

	@ConfigFile(name = "sectioned", section = "client")
	public static final class Client {
		@ConfigOption
		@YamlComment("A count.")
		public static int count = 1;
	}

	@Test
	void sectionsWriteEachClassUnderItsKey() throws IOException {
		Common.flag = true;
		Client.count = 1;
		YamlConfig.load(dir, Client.class, Common.class);
		String text = Files.readString(dir.resolve("sectioned.yaml"));
		assertTrue(text.contains("client:\n  # A count.\n  count: 1\n\n"
			+ "# The common options.\ncommon:\n  # A flag.\n  flag: true\n"), text);
	}

	@Test
	void sectionsReadEachClassFromItsKey() throws IOException {
		Files.writeString(dir.resolve("sectioned.yaml"), "client:\n  count: 8\ncommon:\n  flag: false\n");
		YamlConfig.load(dir, Client.class, Common.class);
		assertEquals(8, Client.count);
		assertFalse(Common.flag);
		Common.flag = true;
		Client.count = 1;
	}

	@Test
	void unknownKeysAndSectionsStayInASectionedFile() throws IOException {
		Files.writeString(dir.resolve("sectioned.yaml"), "client:\n  count: 8\n  extra: 1\nold: 2\n");
		YamlConfig.load(dir, Client.class, Common.class);
		String text = Files.readString(dir.resolve("sectioned.yaml"));
		assertTrue(text.contains("  extra: 1\n"), text);
		assertTrue(text.contains("old: 2\n"), text);
		Client.count = 1;
	}

	@Test
	void aSectionThatIsNotAMapMakesTheFileInvalid() throws IOException {
		Files.writeString(dir.resolve("sectioned.yaml"), "client: 5\ncommon:\n  flag: false\n");
		YamlConfig.load(dir, Client.class, Common.class);
		assertTrue(Common.flag);
		assertEquals("client: 5\ncommon:\n  flag: false\n", Files.readString(dir.resolve("sectioned.yaml")));
	}

	@Test
	void classesOfOtherFilesAreRefused() {
		assertThrows(IllegalArgumentException.class, () -> YamlConfig.load(dir, Client.class, Sample.class));
	}
}
