// Gives a wolf an inventory. The mixin only holds and saves it. The rules are in the storage package.
// The drop on death is in LivingEntityMixin, because Wolf does not override dropCustomDeathLoot.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.storage.WolfInventory;
import dev.satyrn.wolfarmor.storage.WolfInventoryIO;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Wolf.class)
public abstract class WolfMixin implements WolfStorage {
	@Unique
	private WolfInventory wolfarmor$inventory;

	@Override
	public WolfInventory wolfarmor$inventory() {
		if (this.wolfarmor$inventory == null) {
			this.wolfarmor$inventory = new WolfInventory((Wolf) (Object) this);
		}
		return this.wolfarmor$inventory;
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$save(ValueOutput output, CallbackInfo ci) {
		WolfInventoryIO.save(output, this.wolfarmor$inventory());
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$load(ValueInput input, CallbackInfo ci) {
		WolfInventoryIO.load(input, this.wolfarmor$inventory());
	}
}
