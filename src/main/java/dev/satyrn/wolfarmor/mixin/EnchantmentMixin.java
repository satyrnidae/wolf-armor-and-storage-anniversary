// Lets wolf armor take the enchantments of the tag wolfarmor:wolf_armor. The vanilla tests look at the item type only,
// so a wolf armor stack on a horse armor base fails them. The mixin tests the stack. Vanilla horse armor stays refused.
// isPrimaryItem needs its own hook, because an enchantment may list primary items that exclude the base item.
// The rules come from WolfArmorServices.
package dev.satyrn.wolfarmor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.satyrn.wolfarmor.services.WolfArmorEnchantRules;
import dev.satyrn.wolfarmor.services.WolfArmorServices;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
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

	/** Location effects, such as Frost Walker and Soul Speed, test the slot in Enchantment itself. */
	@WrapOperation(method = "runLocationChangedEffects",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
	private boolean wolfarmor$locationSlot(Enchantment enchantment, EquipmentSlot slot, Operation<Boolean> original,
		@Local(argsOnly = true) EnchantedItemInUse item) {
		return WolfArmorServices.enchantRules().matchingSlot(original.call(enchantment, slot), enchantment, slot,
			item.itemStack());
	}

	/** The map of the worn items that an enchantment applies to. */
	@WrapOperation(method = "getSlotItems",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
	private boolean wolfarmor$slotItems(Enchantment enchantment, EquipmentSlot slot, Operation<Boolean> original,
		@Local(argsOnly = true) LivingEntity entity) {
		return WolfArmorServices.enchantRules().matchingSlot(original.call(enchantment, slot), enchantment, slot,
			entity.getItemBySlot(slot));
	}

	private void wolfarmor$decide(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		WolfArmorEnchantRules rules = WolfArmorServices.enchantRules();
		if (rules.isWolfArmor(stack)) {
			cir.setReturnValue(rules.accepts((Enchantment) (Object) this));
		}
	}
}
