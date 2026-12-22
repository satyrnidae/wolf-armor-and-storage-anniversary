// The pose of the Mangudai riders, by wolf entity id, as the server sent it. The render code reads it here.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.network.MangudaiPayload;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.MangudaiKind;
import java.util.HashMap;
import java.util.Map;

public final class ClientMangudaiStore {
	private static final Map<Integer, MangudaiPayload> RIDERS = new HashMap<>();

	private ClientMangudaiStore() {
	}

	/** The last pose of the rider of the wolf, or null if the wolf has no rider. */
	public static MangudaiPayload get(int wolfId) {
		return RIDERS.get(wolfId);
	}

	public static void set(MangudaiPayload payload) {
		if (payload.kind() == MangudaiKind.NONE) {
			RIDERS.remove(payload.wolfId());
		} else {
			RIDERS.put(payload.wolfId(), payload);
		}
	}

	/** Called when the wolf unloads, so the next load does not show stale data. */
	public static void remove(int wolfId) {
		RIDERS.remove(wolfId);
	}

	/** Called when the client leaves a world. Entity ids are only unique inside one world. */
	public static void clear() {
		RIDERS.clear();
	}
}
