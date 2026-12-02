// Gives a wolf its mod state. The mixin only holds, saves and loads it. The rules are in the storage package.
// The drop on death is in LivingEntityMixin, because Wolf does not override dropCustomDeathLoot.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.net.NameSync;
import dev.satyrn.wolfarmor.storage.WolfData;
import dev.satyrn.wolfarmor.storage.WolfInventoryIO;
import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.server.level.ServerLevel;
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
	private WolfData wolfarmor$data;

	@Override
	public WolfData wolfarmor$data() {
		if (this.wolfarmor$data == null) {
			this.wolfarmor$data = new WolfData((Wolf) (Object) this);
		}
		return this.wolfarmor$data;
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$save(ValueOutput output, CallbackInfo ci) {
		WolfInventoryIO.save(output, this.wolfarmor$data());
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$load(ValueInput input, CallbackInfo ci) {
		WolfInventoryIO.load(input, this.wolfarmor$data());
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void wolfarmor$flushOverflow(CallbackInfo ci) {
		Wolf wolf = (Wolf) (Object) this;
		if (this.wolfarmor$data != null && !this.wolfarmor$data.overflow.isEmpty()
			&& wolf.level() instanceof ServerLevel level) {
			WolfStorage.dropOverflow(wolf, level);
		}
		if (wolf.level() instanceof ServerLevel level) {
			NameSync.tick(wolf, level);
		}
	}
}
