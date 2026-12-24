// The texture and the item model names of a wolf chest. The variant and the copper weathering stage pick
// them. The names are plain strings, so the client layer, the display rig and datagen use the same table.
package dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import java.util.List;

public final class ChestTextureLookup {
	private static final List<CopperWeatheringStage> ONLY_UNAFFECTED = List.of(CopperWeatheringStage.UNAFFECTED);

	private ChestTextureLookup() {
	}

	/** The stages that a variant shows. Only the copper chest has more than 1. */
	public static List<CopperWeatheringStage> stagesOf(ChestVariant chestVariant) {
		return chestVariant == ChestVariant.COPPER ? List.of(CopperWeatheringStage.values()) : ONLY_UNAFFECTED;
	}

	/** The weathering stage of the chest item of a wolf. It is UNAFFECTED for a variant without stages. */
	public static CopperWeatheringStage weathering(WolfData data) {
		CopperWeatheringStage stage = CopperWeatheringStage.of(data.chestItem().getItem());
		return stage == null ? CopperWeatheringStage.UNAFFECTED : stage;
	}

	/** The name of the entity texture, without the folder and the extension. */
	public static String texture(ChestVariant chestVariant, CopperWeatheringStage weathering) {
		return switch (chestVariant) {
			case ENDER -> "ender_chest";
			case COPPER -> weathering.texture();
			default -> "chest";
		};
	}

	/** The name of the item model pair, without the side suffix. */
	public static String model(ChestVariant chestVariant, CopperWeatheringStage weathering) {
		return switch (chestVariant) {
			case ENDER -> "wolf_ender_chest";
			case COPPER -> "wolf_" + weathering.texture();
			default -> "wolf_chest";
		};
	}
}
