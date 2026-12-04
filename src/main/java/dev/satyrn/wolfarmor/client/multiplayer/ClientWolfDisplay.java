// The display items of the wolves, by entity id, as the server sent them. The render code reads them here.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfDisplay;
import java.util.HashMap;
import java.util.Map;

public final class ClientWolfDisplay {
	private static final Map<Integer, WolfDisplay> WOLVES = new HashMap<>();

	private ClientWolfDisplay() {
	}

	public static WolfDisplay get(int wolfId) {
		return WOLVES.getOrDefault(wolfId, WolfDisplay.EMPTY);
	}

	public static void set(int wolfId, WolfDisplay display) {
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
