// The status of tamed wolves, as the server last sent it, by entity id. The client has no other way to know the food
// level, the saturation, the absorption and the effects of a wolf. The stats under the name tag read it.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.network.WolfStatusPayload;
import java.util.HashMap;
import java.util.Map;

public final class ClientWolfStatus {
	private static final Map<Integer, WolfStatusPayload> WOLVES = new HashMap<>();

	private ClientWolfStatus() {
	}

	public static void set(WolfStatusPayload payload) {
		WOLVES.put(payload.wolfId(), payload);
	}

	/** The last status of the wolf, or null if the server sent none. */
	public static WolfStatusPayload get(int wolfId) {
		return WOLVES.get(wolfId);
	}

	/** Called when a wolf leaves the client level, so a new entity with the same id starts without old values. */
	public static void remove(int wolfId) {
		WOLVES.remove(wolfId);
	}

	/** Called when the client leaves a world. Entity ids are only unique inside one world. */
	public static void clear() {
		WOLVES.clear();
	}
}
