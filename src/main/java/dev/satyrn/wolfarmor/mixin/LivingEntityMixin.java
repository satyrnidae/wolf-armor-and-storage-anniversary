// Drops the inventory of a wolf when it dies. LivingEntity declares the hook, so the injection must target it.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.storage.WolfStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
	private void wolfarmor$dropWolfInventory(ServerLevel level, DamageSource source, boolean killedByPlayer,
		CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			WolfStorage.dropAll(wolf, level);
		}
	}
}
