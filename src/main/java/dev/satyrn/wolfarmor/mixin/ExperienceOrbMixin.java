// An experience orb flies to a tamed wolf that needs experience, and the wolf takes it. The decisions are in
// Mending, which WolfArmorServices hands over.
package dev.satyrn.wolfarmor.mixin;

import dev.satyrn.wolfarmor.services.OrbWolfAttraction;
import dev.satyrn.wolfarmor.services.WolfArmorServices;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
	@Shadow
	private int count;
	@Shadow
	private Player followingPlayer;
	@Unique
	private WeakReference<Wolf> wolfarmor$wolf;

	// Runs before the player pull. A wolf that is the nearer taker replaces the player pull for this tick.
	@Inject(method = "followNearbyPlayer", at = @At("HEAD"), cancellable = true)
	private void wolfarmor$followWolf(CallbackInfo ci) {
		ExperienceOrb orb = (ExperienceOrb) (Object) this;
		if (orb.level().isClientSide()) {
			return;
		}
		Wolf wolf = WolfArmorServices.orbAttraction().target(orb, wolfarmor$wolf == null ? null : wolfarmor$wolf.get());
		wolfarmor$wolf = wolf == null ? null : new WeakReference<>(wolf);
		if (wolf != null) {
			followingPlayer = null;
			WolfArmorServices.orbAttraction().pull(orb, wolf);
			// The client orb follows the local player only, so the server sends each change of motion.
			((EntityAccessor) orb).wolfarmor$setNeedsSync(true);
			ci.cancel();
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void wolfarmor$wolfTouch(CallbackInfo ci) {
		ExperienceOrb orb = (ExperienceOrb) (Object) this;
		Wolf wolf = wolfarmor$wolf == null ? null : wolfarmor$wolf.get();
		OrbWolfAttraction attraction = WolfArmorServices.orbAttraction();
		if (wolf == null || orb.level().isClientSide() || orb.isRemoved() || !attraction.touches(orb, wolf)) {
			return;
		}
		if (!attraction.collect(wolf, orb)) {
			// The wolf does not want this orb now. The orb searches again on its next search tick.
			wolfarmor$wolf = null;
			return;
		}
		if (--count <= 0) {
			orb.discard();
		}
	}
}
