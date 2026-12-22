// Gives a wolf its mod state. The mixin only holds, saves and loads it. The rules are in the storage package.
// The drop on death is in LivingEntityMixin, because Wolf does not override dropCustomDeathLoot.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.config.WolfConfig;
import dev.satyrn.wolfarmor.network.DisplaySync;
import dev.satyrn.wolfarmor.network.NameSync;
import dev.satyrn.wolfarmor.network.StatusSync;
import dev.satyrn.wolfarmor.world.entity.DisplayRig;
import dev.satyrn.wolfarmor.world.entity.ai.control.WolfMoveControl;
import dev.satyrn.wolfarmor.world.entity.ai.goal.EatStrafeGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.MangudaiRangedGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.MangudaiSpearGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.PersonalityScanGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.SpearSpacingGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.TimidFleeGoal;
import dev.satyrn.wolfarmor.world.entity.ai.goal.WildWolfFoodGoal;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfData;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.WolfHooks;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Howl;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.behavior.Personality;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.enchantment.mangudai.Mangudai;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.gear.chest.ChestInventoryIO;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.AutoEat;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.Hunger;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.HungerTick;
import dev.satyrn.wolfarmor.world.entity.animal.wolf.hunger.MouthFood;
import dev.satyrn.wolfarmor.world.item.enchantment.ArmorEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Wolf.class)
public abstract class WolfMixin implements WolfHooks {
	@Unique
	private WolfData wolfarmor$data;

	@Override
	public WolfData wolfarmor$data() {
		if (this.wolfarmor$data == null) {
			this.wolfarmor$data = new WolfData((Wolf) (Object) this);
		}
		return this.wolfarmor$data;
	}

	@Override
	public void wolfarmor$exhaust(float amount) {
		Hunger.exhaust((Wolf) (Object) this, amount);
	}

	/** The food of a meal from the ground is not part of the save. It goes back after the save. */
	@Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
	private void wolfarmor$hideMealFood(ValueOutput output, CallbackInfo ci) {
		this.wolfarmor$data().mouthFood.beforeSave(MouthFood.handOf((Wolf) (Object) this));
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$save(ValueOutput output, CallbackInfo ci) {
		ChestInventoryIO.save(output, this.wolfarmor$data());
		this.wolfarmor$data().mouthFood.afterSave(MouthFood.handOf((Wolf) (Object) this));
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void wolfarmor$load(ValueInput input, CallbackInfo ci) {
		ChestInventoryIO.load(input, this.wolfarmor$data());
	}

	/** Curse of Binding. Shears do not take cursed armor off a wolf, unless the player is in creative mode. */
	@Inject(method = "canShearEquipment", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$binding(Player player, CallbackInfoReturnable<Boolean> cir) {
		ItemStack armor = ((Wolf) (Object) this).getBodyArmorItem();
		if (!ArmorEnchantments.canRemove(armor, player)) {
			cir.setReturnValue(false);
		}
	}

	/** A wolf that dies in a meal gets its own main hand item back first, so the food does not drop in its place. */
	@Inject(method = "die", at = @At("HEAD"))
	private void wolfarmor$endMeal(DamageSource source, CallbackInfo ci) {
		AutoEat.cancel((Wolf) (Object) this);
		this.wolfarmor$data().mouthFood.release(MouthFood.handOf((Wolf) (Object) this));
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
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(2, new EatStrafeGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new SpearSpacingGoal((Wolf) (Object) this, control));
		// The spear rider goal outranks the vanilla melee goal (5). The goal of the projectile riders ranks below it.
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new MangudaiSpearGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(6, new MangudaiRangedGoal((Wolf) (Object) this, control));
		((MobAccessor) this).wolfarmor$goalSelector().addGoal(3, new TimidFleeGoal((Wolf) (Object) this));
		((MobAccessor) this).wolfarmor$targetSelector().addGoal(4, new PersonalityScanGoal((Wolf) (Object) this));
	}

	/** A wolf gets a random personality when it spawns. A pup from breeding does not spawn, so it gets none here. */
	@Inject(method = "finalizeSpawn", at = @At("RETURN"))
	private void wolfarmor$randomPersonality(ServerLevelAccessor level, DifficultyInstance difficulty,
		EntitySpawnReason reason, SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
		Wolf wolf = (Wolf) (Object) this;
		this.wolfarmor$data().personality = Personality.random(wolf.getRandom().nextInt(Personality.values().length));
	}

	/** A pup gets the average personality of its parents. */
	@Inject(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)"
		+ "Lnet/minecraft/world/entity/animal/wolf/Wolf;", at = @At("RETURN"))
	private void wolfarmor$pupPersonality(ServerLevel level, AgeableMob partner, CallbackInfoReturnable<Wolf> cir) {
		Wolf pup = cir.getReturnValue();
		if (pup != null && partner instanceof Wolf other) {
			Wolf wolf = (Wolf) (Object) this;
			WolfHooks.of(pup).personality = Personality.blend(this.wolfarmor$data().personality,
				WolfHooks.of(other).personality, wolf.getRandom().nextBoolean());
		}
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void wolfarmor$flushOverflow(CallbackInfo ci) {
		Wolf wolf = (Wolf) (Object) this;
		if (this.wolfarmor$data != null && !this.wolfarmor$data.hasOverflow()
			&& wolf.level() instanceof ServerLevel level) {
			this.wolfarmor$data().dropOverflow(level);
		}
		if (wolf.level() instanceof ServerLevel level) {
			WolfData data = this.wolfarmor$data();
			// The goal releases the food. If the goal does not run, for example with NoAI, the mixin releases it.
			if (data.mouthFood.held() && ((MobAccessor) this).wolfarmor$goalSelector().getAvailableGoals().stream()
				.noneMatch(goal -> goal.isRunning() && goal.getGoal() instanceof WildWolfFoodGoal)) {
				data.mouthFood.release(MouthFood.handOf(wolf));
			}
			Howl.tick(wolf, level, data);
			if (WolfConfig.hunger) {
				HungerTick.tick(wolf, level, data);
			}
			if (wolf.isTame()) {
				AutoEat.tick(wolf, level, data);
			}
			NameSync.tick(wolf, level);
			StatusSync.tick(wolf);
			Mangudai.tick(wolf, level, data);
			DisplaySync.tick(wolf);
			DisplayRig.tick(wolf);
		}
	}
}
