// Fails if a class of world/entity reads data.inventory() directly. A wolf may use only data.carried(), because
// a copper chest and an ender chest are storage for the owner and for golems. The classes in the allowed list own
// the container.
package dev.satyrn.wolfarmor.world.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class InventoryReadScanTest {
	private static final Path ROOT = Path.of("src/main/java/dev/satyrn/wolfarmor/world/entity");
	/**
	 * The container itself, its save code, the drops, the attach and remove actions, and the launcher eviction. The
	 * golem pickup is here too, because a Copper Golem takes items from the copper chest of a wolf.
	 */
	private static final Set<String> ALLOWED = Set.of("WolfData.java", "ChestInventory.java", "ChestInventoryIO.java",
		"WolfHooks.java", "PlayerActions.java", "Gear.java", "PickUpFromWolf.java");
	/** A read of the field. The open state of the container is a menu state, so it may stay. */
	private static final Pattern READ = Pattern.compile(
		"\\.inventory\\(\\)(?!\\.isOpen\\(\\))");

	@Test
	void noReaderOutsideTheAllowedClassesUsesTheInventoryField() throws IOException {
		List<String> offenders = new ArrayList<>();
		try (Stream<Path> files = Files.walk(ROOT)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				if (ALLOWED.contains(file.getFileName().toString())) {
					continue;
				}
				List<String> lines = Files.readAllLines(file);
				for (int i = 0; i < lines.size(); i++) {
					String line = lines.get(i);
					if (!isComment(line) && READ.matcher(line).find()) {
						offenders.add(file.getFileName() + ":" + (i + 1) + " " + line.strip());
					}
				}
			}
		}
		assertTrue(offenders.isEmpty(), "Use data.carried() in place of data.inventory(): " + offenders);
	}

	/** True for a line of a line comment or a block comment. */
	private static boolean isComment(String line) {
		String text = line.stripLeading();
		return text.startsWith("//") || text.startsWith("/*") || text.startsWith("*");
	}

	@Test
	void theScanFindsADirectRead() {
		assertTrue(READ.matcher("ItemStack s = data.inventory().getItem(0);").find());
		assertTrue(READ.matcher("WolfHooks.of(wolf).inventory().setChanged();").find());
		assertTrue(READ.matcher("d.inventory().getItem(0);").find());
		assertTrue(!READ.matcher("data.inventory().isOpen()").find());
	}
}
