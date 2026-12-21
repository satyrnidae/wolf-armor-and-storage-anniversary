// Turns the result of the vanilla netherite horse armor smithing recipe into netherite wolf armor, if the base is a
// diamond wolf armor. The rules are in NetheriteUpgrade, which WolfArmorServices hands over.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.services.WolfArmorServices;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
	@Shadow
	@Final
	private Level level;

	@Inject(method = "createResult", at = @At("TAIL"))
	private void wolfarmor$netheriteUpgrade(CallbackInfo ci) {
		if (!(this.level instanceof ServerLevel serverLevel)) {
			return;
		}
		SmithingMenu menu = (SmithingMenu) (Object) this;
		Slot slot = menu.getSlot(menu.getResultSlot());
		ItemStack result = slot.getItem();
		if (!result.isEmpty()) {
			ItemStack fixed = WolfArmorServices.smithingFix().fix(result, serverLevel.registryAccess());
			if (fixed != result) {
				slot.set(fixed);
			}
		}
	}
}
