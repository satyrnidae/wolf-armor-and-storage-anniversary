// Which wolves have a chest, and of which kind, by entity id. The server sends them in a payload and the render code
// reads them here.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfChestKind;
import java.util.HashMap;
import java.util.Map;

public final class ClientChestStore {
	private static final Map<Integer, WolfChestKind> CHEST_WOLVES = new HashMap<>();

	private ClientChestStore() {
	}

	public static boolean has(int wolfId) {
		return CHEST_WOLVES.containsKey(wolfId);
	}

	/** True if the wolf has an ender chest. */
	public static boolean isEnder(int wolfId) {
		return CHEST_WOLVES.get(wolfId) == WolfChestKind.ENDER;
	}

	public static void set(int wolfId, boolean chest, int kind) {
		if (chest) {
			CHEST_WOLVES.put(wolfId, WolfChestKind.fromCode(kind));
		} else {
			CHEST_WOLVES.remove(wolfId);
		}
	}

	/** Called when the wolf unloads, so the next load does not show stale data. */
	public static void remove(int wolfId) {
		CHEST_WOLVES.remove(wolfId);
	}

	/** Called when the client leaves a world. Entity ids are only unique inside one world. */
	public static void clear() {
		CHEST_WOLVES.clear();
	}
}
