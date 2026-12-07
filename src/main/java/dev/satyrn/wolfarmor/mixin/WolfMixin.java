// Gives a wolf its mod state. The mixin only holds, saves and loads it. The rules are in the storage package.
// The drop on death is in LivingEntityMixin, because Wolf does not override dropCustomDeathLoot.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.DisplaySync;
import dev.satyrn.wolfarmor.network.NameSync;
import dev.satyrn.wolfarmor.network.StatusSync;
import dev.satyrn.wolfarmor.world.entity.DisplayRig;
import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WildWolfFoodGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfEatStrafeGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfMangudaiRangedGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfMangudaiSpearGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfPersonalityScanGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfSpearGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WolfTimidFleeGoal;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfAutoEat;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfMouthFood;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfGear;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHowl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHungerTick;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfInventoryIO;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfStorage;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfPersonality;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import dev.satyrn.wolfarmor.world.item.enchantment.WolfEnchantments;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.damagesource.DamageSource;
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

	/** The food of a meal from the ground is not part of the save. It goes back after the save. */
	@Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
	private void wolfarmor$hideMealFood(ValueOutput output, CallbackInfo ci) {
		this.wolfarmor$data().mouthFood.beforeSave(WolfMouthFood.handOf((Wolf) (Object) this));
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$save(ValueOutput output, CallbackInfo ci) {
		WolfInventoryIO.save(output, this.wolfarmor$data());
		this.wolfarmor$data().mouthFood.afterSave(WolfMouthFood.handOf((Wolf) (Object) this));
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$load(ValueInput input, CallbackInfo ci) {
		WolfInventoryIO.load(input, this.wolfarmor$data());
		// A bow or a crossbow in a hand moves to the chest. The overflow drops at the next tick.
		WolfGear.evictLaunchers((Wolf) (Object) this, this.wolfarmor$data());
	}

	/** Curse of Binding. Shears do not take cursed armor off a wolf, unless the player is in creative mode. */
	@Inject(method = "canShearEquipment", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$binding(Player player, CallbackInfoReturnable<Boolean> cir) {
		ItemStack armor = ((Wolf) (Object) this).getBodyArmorItem();
		if (!WolfEnchantments.canRemove(armor, player)) {
			cir.setReturnValue(false);
		}
	}

	/** A wolf that dies in a meal gets its own main hand item back first, so the food does not drop in its place. */
	@Inject(method = "die", at = @At("HEAD"))
	private void wolfarmor$endMeal(DamageSource source, CallbackInfo ci) {
		WolfAutoEat.cancel((Wolf) (Object) this);
		this.wolfarmor$data().mouthFood.release(WolfMouthFood.handOf((Wolf) (Object) this));
	}

	/**
	 * A hungry wolf walks to food on the ground and eats it. A wolf with a spear keeps its distance. The spear goal
	 * ranks above the leap goal (4) and the melee goal (5), so it takes over the movement.
	 */
	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void wolfarmor$foodGoal(CallbackInfo ci) {
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(5, new WildWolfFoodGoal((Wolf) (Object) this));
		WolfMoveControl control = new WolfMoveControl((Wolf) (Object) this);
		((MobAccessor) this).wolfarmor$setMoveControl(control);
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(2, new WolfEatStrafeGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new WolfSpearGoal((Wolf) (Object) this, control));
		// The spear rider goal outranks the vanilla melee goal (5). The goal of the projectile riders ranks below it.
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new WolfMangudaiSpearGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(6, new WolfMangudaiRangedGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new WolfTimidFleeGoal((Wolf) (Object) this));
		((MobAccessor) this).wolfarmor$targetSelector().addGoal(4, new WolfPersonalityScanGoal((Wolf) (Object) this));
	}

	/** A wolf gets a random personality when it spawns. A pup from breeding does not spawn, so it gets none here. */
	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void wolfarmor$randomPersonality(ServerLevelAccessor level, DifficultyInstance difficulty,
		EntitySpawnReason reason, SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
		Wolf wolf = (Wolf) (Object) this;
		this.wolfarmor$data().personality = WolfPersonality.random(wolf.getRandom().nextInt(WolfPersonality.values().length));
	}

	/** A pup gets the average personality of its parents. */
	@Inject(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)"
		+ "Lnet/minecraft/world/entity/animal/wolf/Wolf;", at = @At("RETURN"))
	private void wolfarmor$pupPersonality(ServerLevel level, AgeableMob partner, CallbackInfoReturnable<Wolf> cir) {
		Wolf pup = cir.getReturnValue();
		if (pup != null && partner instanceof Wolf other) {
			Wolf wolf = (Wolf) (Object) this;
			WolfStorage.of(pup).personality = WolfPersonality.blend(this.wolfarmor$data().personality,
				WolfStorage.of(other).personality, wolf.getRandom().nextBoolean());
		}
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void wolfarmor$flushOverflow(CallbackInfo ci) {
		Wolf wolf = (Wolf) (Object) this;
		if (this.wolfarmor$data != null && !this.wolfarmor$data.overflow.isEmpty()
			&& wolf.level() instanceof ServerLevel level) {
			WolfStorage.dropOverflow(wolf, level);
		}
		if (wolf.level() instanceof ServerLevel level) {
			WolfData data = this.wolfarmor$data();
			// The goal releases the food. If the goal does not run, for example with NoAI, the mixin releases it.
			if (data.mouthFood.held() && ((MobAccessor) this).wolfarmor$goalSelector().getAvailableGoals().stream()
				.noneMatch(goal -> goal.isRunning() && goal.getGoal() instanceof WildWolfFoodGoal)) {
				data.mouthFood.release(WolfMouthFood.handOf(wolf));
			}
			WolfHowl.tick(wolf, level, data);
			if (WolfConfig.hunger) {
				WolfHungerTick.tick(wolf, level, data);
			}
			if (wolf.isTame()) {
				WolfAutoEat.tick(wolf, level, data);
			}
			NameSync.tick(wolf, level);
			StatusSync.tick(wolf);
			Mangudai.tick(wolf, level, data);
			DisplaySync.tick(wolf);
			DisplayRig.tick(wolf);
		}
	}
}
