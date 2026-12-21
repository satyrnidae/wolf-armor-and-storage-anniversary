// The display items of the wolves, by entity id, as the server sent them. The render code reads them here.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import java.util.HashMap;
import java.util.Map;

public final class ClientWolfDisplay {
	private static final Map<Integer, DisplayItems> WOLVES = new HashMap<>();

	private ClientWolfDisplay() {
	}

	public static DisplayItems get(int wolfId) {
		return WOLVES.getOrDefault(wolfId, DisplayItems.EMPTY);
	}

	public static void set(int wolfId, DisplayItems display) {
		WOLVES.put(wolfId, display);
	}

	/** Called when the wolf unloads, so the next load does not show stale data. */
	public static void remove(int wolfId) {
		WOLVES.remove(wolfId);
	}

	/** Called when the client leaves a world. Entity ids are only unique inside one world. */
	public static void clear() {
		WOLVES.clear();
	}
}
