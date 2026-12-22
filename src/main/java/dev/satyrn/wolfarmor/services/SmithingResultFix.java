// Corrects the result slot of a smithing table. The smithing mixin calls this interface only.
package dev.satyrn.wolfarmor.services;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface SmithingResultFix {
	/** The stack to show in the result slot. Returns the same stack if nothing changes. */
	ItemStack fix(ItemStack result, RegistryAccess access);
}
