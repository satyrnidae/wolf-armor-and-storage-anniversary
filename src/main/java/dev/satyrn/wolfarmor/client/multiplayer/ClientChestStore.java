// Which wolves have a chest, and of which variant, by entity id. The server sends them in a payload and the render code
// reads them here.
package dev.satyrn.wolfarmor.client.multiplayer;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestVariant;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import java.util.HashMap;
import java.util.Map;

public final class ClientChestStore {
	private record Chest(ChestVariant chestVariant, CopperWeatheringStage weathering) {
	}

	private static final Map<Integer, Chest> CHEST_WOLVES = new HashMap<>();

	private ClientChestStore() {
	}

	public static boolean has(int wolfId) {
		return CHEST_WOLVES.containsKey(wolfId);
	}

	/** The variant of the chest of the wolf. A wolf without a chest gives a plain chest. */
	public static ChestVariant chestVariant(int wolfId) {
		Chest chest = CHEST_WOLVES.get(wolfId);
		return chest == null ? ChestVariant.PLAIN : chest.chestVariant;
	}

	/** The copper weathering stage of the chest of the wolf. */
	public static CopperWeatheringStage weathering(int wolfId) {
		Chest chest = CHEST_WOLVES.get(wolfId);
		return chest == null ? CopperWeatheringStage.UNAFFECTED : chest.weathering;
	}

	public static void set(int wolfId, boolean chest, int chestVariant, CopperWeatheringStage weathering) {
		if (chest) {
			CHEST_WOLVES.put(wolfId, new Chest(ChestVariant.fromCode(chestVariant), weathering));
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
