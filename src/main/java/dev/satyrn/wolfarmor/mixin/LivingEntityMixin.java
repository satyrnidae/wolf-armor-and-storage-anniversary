// Drops the inventory of a wolf when it dies. LivingEntity declares the hook, so the injection must target it.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.advancements.ModAdvancements;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Targeting;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.DisplayItems;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.Shield;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.Hunger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
	private void wolfarmor$dropWolfInventory(ServerLevel level, DamageSource source, boolean killedByPlayer,
		CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			WolfHooks.of(wolf).dropAll(level);
			WolfHooks.of(wolf).dropChestItem(level);
		}
	}

	/** Damage costs a tamed wolf hunger. The amount depends on the damage source, as it does for a player. */
	@Inject(method = "hurtServer", at = @At("RETURN"))
	private void wolfarmor$hurtExhaustion(ServerLevel level, DamageSource source, float amount,
		CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (Object) this instanceof Wolf wolf) {
			Hunger.onHurt(wolf, source);
		}
	}

	/**
	 * A wolf that a friendly wolf hurts does not take it as the attacker. The wolf of the same owner may hit it by chance,
	 * for example with an arrow of a Mangudai rider. The vanilla retaliation goal reads this field, so it stays empty.
	 */
	@Inject(method = "setLastHurtByMob", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$ignoreFriendlyWolf(LivingEntity hurtBy, CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf && Targeting.ignoresAttacker(wolf, hurtBy)) {
			ci.cancel();
		}
	}

	/**
	 * A tamed wolf in a fight turns to the last entity that hurt it. The vanilla retaliation goal ranks below the owner
	 * goals, so it never replaces a running target. The owner and the friendly wolves are not valid targets.
	 */
	@Inject(method = "setLastHurtByMob", at = @At("TAIL"))
	private void wolfarmor$retargetAttacker(LivingEntity hurtBy, CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			Targeting.retarget(wolf, hurtBy);
		}
	}

	/** A mod item in the body armor slot of a wolf awards armor_up at once, whichever way it got there. */
	@Inject(method = "onEquipItem", at = @At("HEAD"))
	private void wolfarmor$equipAdvancement(EquipmentSlot slot, ItemStack oldStack, ItemStack stack, CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			ModAdvancements.onEquip(wolf, slot, stack);
		}
	}

	/** A wolf blocks damage from behind with the shield in its off hand. Other entities use vanilla blocking. */
	@Inject(method = "applyItemBlocking", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$shieldBlock(ServerLevel level, DamageSource source, float damage,
		CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof Wolf wolf) {
			float blocked = Shield.block(wolf, level, source, damage);
			if (blocked > 0.0F) {
				cir.setReturnValue(blocked);
			}
		}
	}

	/**
	 * A totem that a wolf shows as its charm saves the wolf from any slot, the chest too. Vanilla checks the hands only.
	 */
	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$charmTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Wolf wolf && DisplayItems.useCharmTotem(wolf, source)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "jumpFromGround", at = @At("TAIL"))
	private void wolfarmor$jumpExhaustion(CallbackInfo ci) {
		if ((Object) this instanceof Wolf wolf) {
			Hunger.onJump(wolf);
		}
	}
}
