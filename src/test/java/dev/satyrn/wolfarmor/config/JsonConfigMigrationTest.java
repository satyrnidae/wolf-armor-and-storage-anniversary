package dev.satyrn.wolfarmor.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.satyrn.wolfarmor.config.yaml.ConfigFile;
import dev.satyrn.wolfarmor.config.yaml.ConfigOption;
import dev.satyrn.wolfarmor.config.yaml.ConfigSchema;
import dev.satyrn.wolfarmor.config.yaml.YamlComment;
import dev.satyrn.wolfarmor.config.yaml.YamlConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class JsonConfigMigrationTest {
	@ConfigFile(name = "sample", section = "common")
	public static final class Sample {
		@ConfigOption
		@YamlComment("A flag.")
		public static boolean autoEat = true;

		@ConfigOption
		@YamlComment("A count.")
		public static int count = 5;
	}

	@ConfigFile(name = "sample", section = "client")
	public static final class Other {
		@ConfigOption
		@YamlComment("A size.")
		public static int size = 1;
	}

	private static final JsonConfigMigration.Source[] SOURCES = {
		new JsonConfigMigration.Source(Other.class, "sample-client"),
		new JsonConfigMigration.Source(Sample.class, "sample")};

	@TempDir
	Path dir;

	@BeforeEach
	void reset() {
		Sample.autoEat = true;
		Sample.count = 5;
		Other.size = 1;
	}

	private void load() {
		YamlConfig.load(dir, Other.class, Sample.class);
	}

	@Test
	void jsonOnlyMigratesToYamlAndIsRenamed() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"auto_eat\": false, \"count\": 9, \"other\": 1}");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertFalse(Sample.autoEat);
		assertEquals(9, Sample.count);
		String yaml = Files.readString(dir.resolve("sample.yaml"));
		assertTrue(yaml.contains("common:\n  # A flag.\n  auto_eat: false\n"), yaml);
		assertFalse(Files.exists(dir.resolve("sample.json")));
		assertTrue(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void bothJsonFilesGoToOneYamlFile() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": 9}");
		Files.writeString(dir.resolve("sample-client.json"), "{\"size\": 4}");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertEquals(9, Sample.count);
		assertEquals(4, Other.size);
		String yaml = Files.readString(dir.resolve("sample.yaml"));
		assertTrue(yaml.indexOf("client:") < yaml.indexOf("common:"), yaml);
		assertTrue(Files.exists(dir.resolve("sample.json.bak")));
		assertTrue(Files.exists(dir.resolve("sample-client.json.bak")));
	}

	@Test
	void twoJsonFilesOfOneClassMigrateToOneSection() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": 9}");
		Files.writeString(dir.resolve("sample-old.json"), "{\"auto_eat\": false}");
		JsonConfigMigration.migrate(dir, new JsonConfigMigration.Source(Sample.class, "sample"),
			new JsonConfigMigration.Source(Sample.class, "sample-old"));
		assertEquals(9, Sample.count);
		assertFalse(Sample.autoEat);
		assertTrue(Files.exists(dir.resolve("sample.json.bak")));
		assertTrue(Files.exists(dir.resolve("sample-old.json.bak")));
	}

	@Test
	void bothFilesReadOnlyTheYaml() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": 9}");
		Files.writeString(dir.resolve("sample.yaml"), "common:\n  count: 2\n");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertEquals(2, Sample.count);
		assertTrue(Files.exists(dir.resolve("sample.json")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void invalidJsonStaysAndTheDefaultsApply() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": \"many\"");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertEquals(5, Sample.count);
		assertTrue(Files.exists(dir.resolve("sample.json")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
		assertTrue(Files.exists(dir.resolve("sample.yaml")));
	}

	@Test
	void invalidJsonDoesNotBlockTheOtherFile() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": [1]}");
		Files.writeString(dir.resolve("sample-client.json"), "{\"size\": 4}");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertEquals(4, Other.size);
		assertTrue(Files.exists(dir.resolve("sample.json")));
		assertTrue(Files.exists(dir.resolve("sample-client.json.bak")));
	}

	@Test
	void wrongTypeInJsonIsInvalidToo() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"auto_eat\": false, \"count\": [1]}");
		JsonConfigMigration.migrate(dir, SOURCES);
		load();
		assertTrue(Sample.autoEat, "no option applies if 1 option is wrong");
		assertTrue(Files.exists(dir.resolve("sample.json")));
	}

	@Test
	void noFilesChangesNothing() throws IOException {
		JsonConfigMigration.migrate(dir, SOURCES);
		assertFalse(Files.exists(dir.resolve("sample.yaml")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void serverKeysMatchTheOldJsonKeys() {
		List<String> keys = ConfigSchema.of(WolfConfig.class).options().stream()
			.map(ConfigSchema.Option::key).toList();
		assertEquals(List.of("hunger", "auto_eat", "starvation", "show_health", "status_in_nameplate", "howl", "display_entities", "mangudai",
			"personalities", "ender_chests", "copper_chests", "golem_pickup"), keys);
	}

	@Test
	void theConfigClassIsTheCommonSection() {
		assertEquals("wolfarmor", ConfigSchema.of(WolfConfig.class).fileName());
		assertEquals("common", ConfigSchema.of(WolfConfig.class).section());
	}

	@Test
	void everyServerOptionHasAComment() {
		for (ConfigSchema.Option option : ConfigSchema.of(WolfConfig.class).options()) {
			assertFalse(option.comment().isBlank(), option.key());
		}
	}
}
