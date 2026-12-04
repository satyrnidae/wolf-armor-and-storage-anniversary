// Makes the effects of armor enchantments run for wolf armor. The vanilla slot test, Enchantment.matchingSlot, refuses
// the body slot for the group armor. The mixin asks WolfEnchantments at the three call sites of that test. The
// attribute lambda has no stack, so forEachModifier hands the stack over in a thread local.
package dev.satyrn.wolfarmor.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.satyrn.wolfarmor.world.item.enchantment.WolfEnchantments;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@WrapOperation(
		method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
			+ "Lnet/minecraft/world/entity/LivingEntity;"
			+ "Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
	private static boolean wolfarmor$iterationSlot(Enchantment enchantment, EquipmentSlot slot,
		Operation<Boolean> original, @Local(argsOnly = true) ItemStack stack) {
		return WolfEnchantments.matchingSlot(original.call(enchantment, slot), enchantment, slot, stack);
	}

	@WrapOperation(
		method = "getRandomItemWith",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
	private static boolean wolfarmor$randomItemSlot(Enchantment enchantment, EquipmentSlot slot,
		Operation<Boolean> original, @Local ItemStack stack) {
		return WolfEnchantments.matchingSlot(original.call(enchantment, slot), enchantment, slot, stack);
	}

	@WrapMethod(method = "forEachModifier(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
		+ "Ljava/util/function/BiConsumer;)V")
	private static void wolfarmor$modifierStack(ItemStack stack, EquipmentSlot slot,
		BiConsumer<Holder<Attribute>, AttributeModifier> consumer, Operation<Void> original) {
		ItemStack previous = WolfEnchantments.modifierStack();
		WolfEnchantments.setModifierStack(stack);
		try {
			original.call(stack, slot, consumer);
		} finally {
			WolfEnchantments.setModifierStack(previous);
		}
	}

	@WrapOperation(
		method = "lambda$forEachModifier$3",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/Enchantment;matchingSlot(Lnet/minecraft/world/entity/EquipmentSlot;)Z"))
	private static boolean wolfarmor$modifierSlot(Enchantment enchantment, EquipmentSlot slot,
		Operation<Boolean> original) {
		return WolfEnchantments.matchingSlot(original.call(enchantment, slot), enchantment, slot,
			WolfEnchantments.modifierStack());
	}
}
