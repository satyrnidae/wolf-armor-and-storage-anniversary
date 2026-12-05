// Checks the slot rule of wolf armor enchantments. Enums only, so the test needs no game bootstrap.
package dev.satyrn.wolfarmor.world.item.enchantment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import org.junit.jupiter.api.Test;

class WolfEnchantmentSlotTest {
	@Test
	void vanillaResultStaysTrue() {
		assertTrue(WolfEnchantments.matchingSlot(true, EquipmentSlot.CHEST, false, List.of()));
		assertTrue(WolfEnchantments.matchingSlot(true, EquipmentSlot.BODY, true, List.of()));
	}

	@Test
	void bodySlotMatchesTheArmorGroups() {
		for (EquipmentSlotGroup group : List.of(EquipmentSlotGroup.ARMOR, EquipmentSlotGroup.HEAD,
			EquipmentSlotGroup.CHEST, EquipmentSlotGroup.LEGS, EquipmentSlotGroup.FEET, EquipmentSlotGroup.BODY)) {
			assertTrue(WolfEnchantments.matchingSlot(false, EquipmentSlot.BODY, true, List.of(group)), group.toString());
		}
	}

	@Test
	void bodySlotRefusesOtherGroups() {
		for (EquipmentSlotGroup group : List.of(EquipmentSlotGroup.MAINHAND, EquipmentSlotGroup.OFFHAND,
			EquipmentSlotGroup.HAND)) {
			assertFalse(WolfEnchantments.matchingSlot(false, EquipmentSlot.BODY, true, List.of(group)), group.toString());
		}
	}

	@Test
	void aStackThatIsNotWolfArmorGetsTheVanillaResult() {
		assertFalse(WolfEnchantments.matchingSlot(false, EquipmentSlot.BODY, false, List.of(EquipmentSlotGroup.ARMOR)));
	}

	@Test
	void otherSlotsGetTheVanillaResult() {
		assertFalse(WolfEnchantments.matchingSlot(false, EquipmentSlot.MAINHAND, true, List.of(EquipmentSlotGroup.ARMOR)));
	}
}
