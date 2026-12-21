// The netherite upgrade of wolf armor. The vanilla smithing recipe for netherite horse armor takes diamond horse armor.
// It accepts a diamond wolf armor, and it copies the components of the base onto the result. The result is then a
// netherite horse armor that still has the diamond tier. This class turns that result into the netherite wolf armor and
// keeps the damage of the base. A real diamond horse armor has no mod data, so it upgrades as in vanilla.
package dev.satyrn.wolfarmor.world.item.crafting;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.satyrn.wolfarmor.WolfArmorMod;
import dev.satyrn.wolfarmor.data.ArmorTiers;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class NetheriteUpgrade {
	private NetheriteUpgrade() {
	}

	/** The stack to show in the result slot, or the same stack if it is not an upgrade of a diamond wolf armor. */
	public static ItemStack fix(ItemStack result, HolderLookup.Provider registries) {
		if (!result.is(Items.NETHERITE_HORSE_ARMOR) || !isDiamondWolfArmor(result)) {
			return result;
		}
		JsonElement json = ArmorTiers.stack(ArmorTiers.tier("netherite"));
		var parsed = ItemStack.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json);
		ItemStack upgraded = parsed.resultOrPartial(error -> WolfArmorMod.LOGGER.warn("Netherite stack: {}", error))
			.orElse(null);
		if (upgraded == null) {
			return result;
		}
		// The damage of the base carries over, so the wear stays.
		upgraded.setDamageValue(result.getDamageValue());
		// The enchantments of the base carry over, as in the vanilla smithing recipe.
		upgraded.set(DataComponents.ENCHANTMENTS, result.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
		return upgraded;
	}

	private static boolean isDiamondWolfArmor(ItemStack stack) {
		CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
		if (custom == null) {
			return false;
		}
		CompoundTag tag = custom.copyTag();
		return tag.getCompoundOrEmpty("wolfarmor").getBooleanOr("is_wolf_armor", false)
			&& "diamond".equals(tag.getStringOr("tier", ""));
	}
}
