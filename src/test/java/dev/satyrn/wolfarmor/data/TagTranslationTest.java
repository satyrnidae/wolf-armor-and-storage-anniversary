// Checks that every item tag of the mod has a name in the en_us lang file. The key is tag.item.wolfarmor.path with the
// slashes of the path turned into periods. Gson and the generated files only, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TagTranslationTest {
	private static final Path RESOURCES = Path.of("src", "generated", "resources");

	@Test
	void everyItemTagHasAName() throws IOException {
		Path tags = RESOURCES.resolve("data/wolfarmor/tags/item");
		JsonObject lang;
		try (var reader = Files.newBufferedReader(RESOURCES.resolve("assets/wolfarmor/lang/en_us.json"))) {
			lang = JsonParser.parseReader(reader).getAsJsonObject();
		}
		List<String> missing = new ArrayList<>();
		try (Stream<Path> files = Files.walk(tags)) {
			files.filter(path -> path.toString().endsWith(".json")).forEach(path -> {
				String name = tags.relativize(path).toString().replace('\\', '/');
				String key = "tag.item.wolfarmor." + name.substring(0, name.length() - ".json".length()).replace('/', '.');
				if (!lang.has(key)) {
					missing.add(key);
				}
			});
		}
		assertEquals(List.of(), missing);
		assertTrue(lang.has("tag.item.wolfarmor.equipment.armor"));
	}
}
