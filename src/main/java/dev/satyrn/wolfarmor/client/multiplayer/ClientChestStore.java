// Which wolves have a chest, by entity id. The server sends the flag in a payload and the render code reads it here.
package dev.satyrn.wolfarmor.client.multiplayer;

import java.util.HashSet;
import java.util.Set;

public final class ClientChestStore {
	private static final Set<Integer> CHEST_WOLVES = new HashSet<>();

	private ClientChestStore() {
	}

	public static boolean has(int wolfId) {
		return CHEST_WOLVES.contains(wolfId);
	}

	public static void set(int wolfId, boolean chest) {
		if (chest) {
			CHEST_WOLVES.add(wolfId);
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
