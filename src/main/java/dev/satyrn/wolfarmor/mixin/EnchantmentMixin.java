// Lets wolf armor take the enchantments of the tag wolfarmor:wolf_armor. The vanilla tests look at the item type only,
// so a wolf armor stack on a horse armor base fails them. The mixin tests the stack. Vanilla horse armor stays refused.
// isPrimaryItem needs its own hook, because an enchantment may list primary items that exclude the base item.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.world.item.enchantment.WolfEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
	@Inject(method = "isSupportedItem", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$supported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		this.wolfarmor$decide(stack, cir);
	}

	@Inject(method = "isPrimaryItem", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$primary(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		this.wolfarmor$decide(stack, cir);
	}

	@Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		this.wolfarmor$decide(stack, cir);
	}

	private void wolfarmor$decide(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (WolfEnchantments.isWolfArmor(stack)) {
			cir.setReturnValue(WolfEnchantments.accepts(this));
		}
	}
}
