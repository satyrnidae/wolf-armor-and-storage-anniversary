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
	@ConfigFile(name = "sample")
	public static final class Sample {
		@ConfigOption
		@YamlComment("A flag.")
		public static boolean autoEat = true;

		@ConfigOption
		@YamlComment("A count.")
		public static int count = 5;
	}

	@TempDir
	Path dir;

	@BeforeEach
	void reset() {
		Sample.autoEat = true;
		Sample.count = 5;
	}

	@Test
	void jsonOnlyMigratesToYamlAndIsRenamed() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"auto_eat\": false, \"count\": 9, \"other\": 1}");
		JsonConfigMigration.migrate(Sample.class, dir, "sample");
		YamlConfig.load(Sample.class, dir);
		assertFalse(Sample.autoEat);
		assertEquals(9, Sample.count);
		assertTrue(Files.exists(dir.resolve("sample.yaml")));
		assertTrue(Files.readString(dir.resolve("sample.yaml")).contains("auto_eat: false"));
		assertFalse(Files.exists(dir.resolve("sample.json")));
		assertTrue(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void bothFilesReadOnlyTheYaml() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": 9}");
		Files.writeString(dir.resolve("sample.yaml"), "count: 2\n");
		JsonConfigMigration.migrate(Sample.class, dir, "sample");
		YamlConfig.load(Sample.class, dir);
		assertEquals(2, Sample.count);
		assertTrue(Files.exists(dir.resolve("sample.json")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void invalidJsonStaysAndTheDefaultsApply() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"count\": \"many\"");
		JsonConfigMigration.migrate(Sample.class, dir, "sample");
		YamlConfig.load(Sample.class, dir);
		assertEquals(5, Sample.count);
		assertTrue(Files.exists(dir.resolve("sample.json")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
		assertTrue(Files.exists(dir.resolve("sample.yaml")));
	}

	@Test
	void wrongTypeInJsonIsInvalidToo() throws IOException {
		Files.writeString(dir.resolve("sample.json"), "{\"auto_eat\": false, \"count\": [1]}");
		JsonConfigMigration.migrate(Sample.class, dir, "sample");
		YamlConfig.load(Sample.class, dir);
		assertTrue(Sample.autoEat, "no option applies if 1 option is wrong");
		assertTrue(Files.exists(dir.resolve("sample.json")));
	}

	@Test
	void noFilesChangesNothing() throws IOException {
		JsonConfigMigration.migrate(Sample.class, dir, "sample");
		assertFalse(Files.exists(dir.resolve("sample.yaml")));
		assertFalse(Files.exists(dir.resolve("sample.json.bak")));
	}

	@Test
	void serverKeysMatchTheOldJsonKeys() {
		List<String> keys = ConfigSchema.of(WolfConfig.class).options().stream()
			.map(ConfigSchema.Option::key).toList();
		assertEquals(List.of("hunger", "auto_eat", "starvation", "show_health", "howl", "display_entities", "mangudai",
			"ender_chests"), keys);
	}

	@Test
	void everyServerOptionHasAComment() {
		for (ConfigSchema.Option option : ConfigSchema.of(WolfConfig.class).options()) {
			assertFalse(option.comment().isBlank(), option.key());
		}
	}

	@Test
	void clientKeysMatchTheOldJsonKeys() {
		List<String> keys = ConfigSchema.of(dev.satyrn.wolfarmor.client.WolfClientConfig.class).options().stream()
			.map(ConfigSchema.Option::key).toList();
		assertEquals(List.of("status_in_nameplate"), keys);
	}
}
