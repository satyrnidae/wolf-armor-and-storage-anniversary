// Checks that the chest payload keeps the chest variant and the copper weathering stage through its codec.
package dev.satyrn.wolfarmor.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.CopperWeatheringStage;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

class ChestPayloadTest {
	private static ChestPayload roundTrip(ChestPayload payload) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		ChestPayload.CODEC.encode(buf, payload);
		return ChestPayload.CODEC.decode(buf);
	}

	@Test
	void everyCopperStageRoundTrips() {
		for (CopperWeatheringStage weathering : CopperWeatheringStage.values()) {
			ChestPayload payload = new ChestPayload(41, true, 2, weathering);
			assertEquals(payload, roundTrip(payload));
		}
	}

	@Test
	void otherVariantsRoundTripWithTheFirstStage() {
		for (int variant = 0; variant <= 1; variant++) {
			ChestPayload payload = new ChestPayload(7 + variant, true, variant, CopperWeatheringStage.UNAFFECTED);
			assertEquals(payload, roundTrip(payload));
		}
		ChestPayload none = new ChestPayload(9, false, 0, CopperWeatheringStage.UNAFFECTED);
		assertEquals(none, roundTrip(none));
	}

	@Test
	void everyStageHasItsOrdinalAsCode() {
		for (CopperWeatheringStage stage : CopperWeatheringStage.values()) {
			assertEquals(stage, CopperWeatheringStage.fromCode(stage.code()));
		}
		assertEquals(0, CopperWeatheringStage.UNAFFECTED.code());
		assertEquals(3, CopperWeatheringStage.OXIDIZED.code());
	}

	@Test
	void outOfRangeCodeGivesTheNearestStage() {
		assertEquals(CopperWeatheringStage.OXIDIZED, CopperWeatheringStage.fromCode(99));
		assertEquals(CopperWeatheringStage.UNAFFECTED, CopperWeatheringStage.fromCode(-4));
	}
}
